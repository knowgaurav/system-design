package com.systemdesign.lld.restaurant;

import com.systemdesign.lld.restaurant.extensions.Discount;
import com.systemdesign.lld.restaurant.extensions.Dish;
import com.systemdesign.lld.restaurant.models.Restaurant;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

public final class RestaurantManagementSystemFacade {
    public record Booking(int table, Instant from, Instant until, String guest) {}

    private final Map<Integer, Integer> tables;
    private final List<Booking> calendar = new ArrayList<>();
    private final Map<String, Integer> stock = new HashMap<>();
    private final Map<Dish, Map<String, Integer>> recipes = new HashMap<>();
    private final Restaurant kitchen;
    private final Discount discount;

    public RestaurantManagementSystemFacade(Map<Integer, Integer> tables, Discount discount) {
        this.tables = Map.copyOf(tables);
        kitchen = new Restaurant(tables);
        this.discount = discount;
    }

    public synchronized Booking book(String name, int guests, Instant from, Instant until) {
        if (guests < 1 || !from.isBefore(until)) {
            throw new IllegalArgumentException();
        }
        int id =
                tables.keySet().stream()
                        .filter(
                                t ->
                                        tables.get(t) >= guests
                                                && calendar.stream()
                                                        .noneMatch(
                                                                b ->
                                                                        b.table == t
                                                                                && from.isBefore(
                                                                                        b.until)
                                                                                && b.from.isBefore(
                                                                                        until)))
                        .min(Comparator.<Integer>comparingInt(tables::get).thenComparingInt(t -> t))
                        .orElseThrow(() -> new IllegalStateException("No table"));
        var b = new Booking(id, from, until, name);
        calendar.add(b);
        return b;
    }

    private final Set<Booking> seated = new HashSet<>();

    public synchronized void arrive(Booking b, Instant now) {
        if (!calendar.contains(b)
                || now.isBefore(b.from)
                || !now.isBefore(b.until)
                || seated.contains(b)) {
            throw new IllegalStateException();
        }
        kitchen.seatAt(b.table);
        seated.add(b);
    }

    public synchronized void menu(Dish dish, Map<String, Integer> needs) {
        if (needs.values().stream().anyMatch(n -> n <= 0)) {
            throw new IllegalArgumentException();
        }
        recipes.put(dish, Map.copyOf(needs));
    }

    public synchronized void supply(String item, int n) {
        if (n < 1) {
            throw new IllegalArgumentException();
        }
        stock.merge(item, n, Math::addExact);
    }

    public synchronized void order(int table, Dish dish) {
        var needs = recipes.get(dish);
        if (needs == null
                || needs.entrySet().stream()
                        .anyMatch(e -> stock.getOrDefault(e.getKey(), 0) < e.getValue())) {
            throw new IllegalStateException("Unavailable");
        }
        kitchen.order(table, dish);
        needs.forEach((key, n) -> stock.merge(key, -n, Integer::sum));
    }

    public synchronized Dish serve(int table) {
        return kitchen.serve(table);
    }

    public synchronized List<Long> split(int table, int points, int people) {
        if (people < 1) {
            throw new IllegalArgumentException();
        }
        long total = discount.total(kitchen.checkout(table).total(), points);
        return IntStream.range(0, people)
                .mapToObj(i -> total / people + (i < total % people ? 1 : 0))
                .toList();
    }
}
