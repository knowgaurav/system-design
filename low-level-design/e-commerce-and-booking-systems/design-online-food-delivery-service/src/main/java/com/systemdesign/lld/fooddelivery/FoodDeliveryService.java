package com.systemdesign.lld.fooddelivery;

import com.systemdesign.lld.fooddelivery.models.Address;
import com.systemdesign.lld.fooddelivery.models.DeliveryAgent;
import com.systemdesign.lld.fooddelivery.models.Order;
import com.systemdesign.lld.fooddelivery.models.Restaurant;
import com.systemdesign.lld.fooddelivery.observer.OrderObserver;
import com.systemdesign.lld.fooddelivery.strategies.assignment.DeliveryAssignmentStrategy;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Place an order from one restaurant, track preparation, assign a courier at pickup and confirm
 * delivery.
 */
public final class FoodDeliveryService {
    private final Map<String, Map<String, Integer>> menus = new HashMap<>();
    private final Map<Long, Order> orders = new HashMap<>();
    private final Set<String> busy = new HashSet<>();
    private long sequence;

    public synchronized void menu(String restaurant, Map<String, Integer> prices) {
        var copy = Map.copyOf(prices);
        if (restaurant.isBlank() || copy.values().stream().anyMatch(p -> p < 1)) {
            throw new IllegalArgumentException("Invalid menu");
        }
        menus.put(restaurant, copy);
    }

    public synchronized Order place(
            String customer, String restaurant, Map<String, Integer> basket) {
        return place(customer, restaurant, basket, 0);
    }

    public synchronized Order place(
            String customer, String restaurant, Map<String, Integer> basket, int distance) {
        if (distance < 0) {
            throw new IllegalArgumentException();
        }
        var items = Map.copyOf(basket);
        var menu = menus.get(restaurant);
        if (customer.isBlank() || items.isEmpty() || menu == null) {
            throw new IllegalArgumentException("Incomplete order");
        }
        long total = distance == 0 ? 0 : Math.multiplyExact(25L + 5L * busy.size(), distance);
        for (var item : items.entrySet()) {
            if (!menu.containsKey(item.getKey()) || item.getValue() <= 0) {
                throw new IllegalArgumentException("Invalid item");
            }
            total = Math.addExact(total, (long) menu.get(item.getKey()) * item.getValue());
        }
        var inventory = stock.get(restaurant);
        if (inventory != null) {
            for (var line : items.entrySet()) {
                if (inventory.getOrDefault(line.getKey(), 0) < line.getValue()) {
                    throw new IllegalStateException("Insufficient ingredients");
                }
            }
            items.forEach((sku, n) -> inventory.merge(sku, -n, Integer::sum));
        }
        return save(
                new Order(
                        ++sequence, customer, restaurant, items, total, null, Order.Stage.PLACED));
    }

    private Order save(Order order) {
        orders.put(order.id(), order);
        return order;
    }

    public synchronized Order track(long id) {
        var order = orders.get(id);
        if (order == null) {
            throw new IllegalArgumentException("Unknown order");
        }
        return order;
    }

    public synchronized Order advance(long id, String actor) {
        var order = track(id);
        String courier = order.courier();
        Order.Stage next;
        switch (order.stage()) {
            case PLACED, PREPARING -> {
                if (!order.restaurant().equals(actor)) {
                    throw new IllegalArgumentException("Wrong restaurant");
                }
                next =
                        order.stage() == Order.Stage.PLACED
                                ? Order.Stage.PREPARING
                                : Order.Stage.READY;
            }
            case READY -> {
                if (actor.isBlank() || !busy.add(actor)) {
                    throw new IllegalStateException("Courier unavailable");
                }
                courier = actor;
                next = Order.Stage.IN_TRANSIT;
            }
            case IN_TRANSIT -> {
                if (!courier.equals(actor)) {
                    throw new IllegalArgumentException("Wrong courier");
                }
                busy.remove(courier);
                next = Order.Stage.DELIVERED;
            }
            default -> throw new IllegalStateException("Order closed");
        }
        return save(
                new Order(
                        id,
                        order.customer(),
                        order.restaurant(),
                        order.items(),
                        order.total(),
                        courier,
                        next));
    }

    public synchronized void cancel(long id, String customer) {
        var order = track(id);
        if (!order.customer().equals(customer) || order.stage() != Order.Stage.PLACED) {
            throw new IllegalStateException("Cannot cancel");
        }
        if (stock.containsKey(order.restaurant())) {
            order.items()
                    .forEach((sku, n) -> stock.get(order.restaurant()).merge(sku, n, Integer::sum));
        }
        save(
                new Order(
                        id,
                        customer,
                        order.restaurant(),
                        order.items(),
                        order.total(),
                        null,
                        Order.Stage.CANCELLED));
    }

    private final Map<String, Map<String, Integer>> stock = new HashMap<>();
    private final Map<Long, Address> tracking = new HashMap<>();
    private final List<OrderObserver> observers = new CopyOnWriteArrayList<>();
    private final Map<Long, Review> reviews = new HashMap<>();

    public record Review(int stars, String text) {}

    public synchronized void supply(String restaurant, String item, int units) {
        if (units < 1) {
            throw new IllegalArgumentException();
        }
        stock.computeIfAbsent(restaurant, k -> new HashMap<>()).merge(item, units, Math::addExact);
    }

    public void observe(OrderObserver observer) {
        observers.add(observer);
    }

    public void locate(long id, String courier, Address position) {
        synchronized (this) {
            var o = track(id);
            if (o.stage() != Order.Stage.IN_TRANSIT || !o.courier().equals(courier)) {
                throw new IllegalStateException();
            }
            tracking.put(id, position);
        }
        observers.forEach(o -> o.location(id, position));
    }

    public synchronized Optional<Address> location(long id) {
        return Optional.ofNullable(tracking.get(id));
    }

    public synchronized void review(long id, String author, int stars, String text) {
        var order = track(id);
        if (stars < 1
                || stars > 5
                || !author.equals(order.customer())
                || order.stage() != Order.Stage.DELIVERED
                || reviews.putIfAbsent(id, new Review(stars, text)) != null) {
            throw new IllegalArgumentException();
        }
    }

    public synchronized double rating(String restaurant) {
        return reviews.entrySet().stream()
                .filter(e -> track(e.getKey()).restaurant().equals(restaurant))
                .mapToInt(e -> e.getValue().stars)
                .average()
                .orElse(0);
    }

    public synchronized Order assign(
            long id,
            Restaurant restaurant,
            List<DeliveryAgent> agents,
            DeliveryAssignmentStrategy strategy) {
        var order = track(id);
        if (!order.restaurant().equals(restaurant.name()) || order.stage() != Order.Stage.READY) {
            throw new IllegalStateException();
        }
        var free = agents.stream().filter(a -> !busy.contains(a.name())).toList();
        return advance(id, strategy.select(free, restaurant.location()).orElseThrow().name());
    }
}
