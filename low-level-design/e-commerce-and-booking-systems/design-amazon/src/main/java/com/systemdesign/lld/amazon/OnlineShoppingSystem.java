package com.systemdesign.lld.amazon;

import com.systemdesign.lld.amazon.exceptions.OutOfStockException;
import com.systemdesign.lld.amazon.models.Order;
import com.systemdesign.lld.amazon.observers.OrderObserver;
import com.systemdesign.lld.amazon.observers.Subject;
import com.systemdesign.lld.amazon.strategies.PaymentStrategy;

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

/** One inventory shared across buyers. All checkout lines succeed or fail together. */
public final class OnlineShoppingSystem implements Subject {
    private final Map<String, Long> prices = new TreeMap<>();
    private final Map<String, Integer> stock = new HashMap<>();
    private final Map<Long, Order> orders = new LinkedHashMap<>();
    private long sequence;

    public synchronized void list(String sku, long price, int units) {
        if (sku.isBlank() || price < 1 || units < 1 || prices.containsKey(sku)) {
            throw new IllegalArgumentException("Invalid listing");
        }
        prices.put(sku, price);
        stock.put(sku, units);
    }

    public synchronized List<String> search(String term) {
        return prices.keySet().stream().filter(s -> s.contains(term) && stock.get(s) > 0).toList();
    }

    public synchronized Order checkout(String buyer, Map<String, Integer> basket) {
        Map<String, Integer> items = Map.copyOf(basket);
        if (items.isEmpty() || buyer.isBlank()) {
            throw new IllegalArgumentException("Incomplete order");
        }
        long total = 0;
        for (var line : items.entrySet()) {
            int units = line.getValue();
            if (units <= 0 || units > stock.getOrDefault(line.getKey(), 0)) {
                throw new OutOfStockException("Unavailable quantity");
            }
            total = Math.addExact(total, Math.multiplyExact(prices.get(line.getKey()), units));
        }
        items.forEach((sku, n) -> stock.merge(sku, -n, Integer::sum));
        var order = new Order(++sequence, buyer, items, total, Order.Status.PLACED);
        orders.put(sequence, order);
        return order;
    }

    public synchronized Order update(long id, Order.Status next) {
        var old = orders.get(id);
        if (old == null) {
            throw new IllegalArgumentException("Unknown order");
        }
        boolean valid = Order.state(old.status()).allows(Order.state(next));
        if (!valid) {
            throw new IllegalStateException("Invalid order transition");
        }
        if (next == Order.Status.CANCELLED) {
            old.items().forEach((sku, n) -> stock.merge(sku, n, Integer::sum));
        }
        var order = new Order(id, old.buyer(), old.items(), old.total(), next);
        orders.put(id, order);
        return order;
    }

    public synchronized List<Order> history(String buyer) {
        return orders.values().stream().filter(o -> o.buyer().equals(buyer)).toList();
    }

    private final Map<String, String> categories = new HashMap<>();
    private final Map<String, Map<String, Review>> reviews = new HashMap<>();
    private final Map<String, Set<String>> wishes = new HashMap<>();
    private final List<OrderObserver> observers = new CopyOnWriteArrayList<>();

    public record Review(int stars, String text) {}

    public synchronized void list(String sku, long price, int units, String category) {
        list(sku, price, units);
        categories.put(sku, category);
    }

    public void observe(OrderObserver o) {
        observers.add(o);
    }

    public synchronized void review(String user, String sku, int stars, String text) {
        if (stars < 1
                || stars > 5
                || history(user).stream()
                        .noneMatch(
                                o ->
                                        o.status() == Order.Status.DELIVERED
                                                && o.items().containsKey(sku))) {
            throw new IllegalArgumentException("Verified purchases only");
        }
        reviews.computeIfAbsent(sku, k -> new HashMap<>()).put(user, new Review(stars, text));
    }

    public synchronized double rating(String sku) {
        return reviews.getOrDefault(sku, Map.of()).values().stream()
                .mapToInt(Review::stars)
                .average()
                .orElse(0);
    }

    public synchronized void wish(String buyer, String sku) {
        if (!prices.containsKey(sku)) {
            throw new IllegalArgumentException();
        }
        wishes.computeIfAbsent(buyer, k -> new TreeSet<>()).add(sku);
    }

    public synchronized Set<String> wishlist(String buyer) {
        return Set.copyOf(wishes.getOrDefault(buyer, Set.of()));
    }

    public synchronized List<String> suggest(String buyer) {
        var bought =
                history(buyer).stream()
                        .filter(o -> o.status() != Order.Status.CANCELLED)
                        .flatMap(o -> o.items().keySet().stream())
                        .collect(Collectors.toSet());
        var interests = bought.stream().map(categories::get).collect(Collectors.toSet());
        return search("").stream()
                .filter(s -> !bought.contains(s) && interests.contains(categories.get(s)))
                .sorted(Comparator.comparingDouble(this::rating).reversed())
                .toList();
    }

    public Order purchase(
            String buyer, Map<String, Integer> items, boolean gift, PaymentStrategy payment) {
        Order result;
        synchronized (this) {
            var order = checkout(buyer, items);
            try {
                long total = Math.addExact(order.total(), gift ? 150 : 0);
                if (!payment.charge(total)) {
                    throw new IllegalStateException("Payment rejected");
                }
                result = new Order(order.id(), buyer, order.items(), total, order.status());
                orders.put(result.id(), result);
            } catch (RuntimeException ex) {
                update(order.id(), Order.Status.CANCELLED);
                throw ex;
            }
        }
        for (var o : observers) {
            o.onEvent(result);
        }
        return result;
    }
}
