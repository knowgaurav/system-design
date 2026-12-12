package com.systemdesign.lld.restaurant.models;

import com.systemdesign.lld.restaurant.extensions.Dish;
import com.systemdesign.lld.restaurant.extensions.KitchenState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;

/** One dining party per table. Orders move from the kitchen queue to the bill. */
public final class Restaurant {
    private static final class Service {
        final Queue<Dish> pending = new ArrayDeque<>();
        final List<Dish> served = new ArrayList<>();
    }

    private final Map<Integer, Integer> tables;
    private final Map<Integer, Service> parties = new HashMap<>();

    public Restaurant(Map<Integer, Integer> capacities) {
        tables = Map.copyOf(capacities);
        if (tables.values().stream().anyMatch(n -> n < 1)) {
            throw new IllegalArgumentException("Invalid capacity");
        }
    }

    public synchronized int seat(int guests) {
        if (guests < 1) {
            throw new IllegalArgumentException("Invalid group size");
        }
        int table =
                tables.keySet().stream()
                        .filter(id -> tables.get(id) >= guests && !parties.containsKey(id))
                        .min(Comparator.<Integer>comparingInt(tables::get).thenComparingInt(i -> i))
                        .orElseThrow(() -> new IllegalStateException("No table"));
        parties.put(table, new Service());
        return table;
    }

    public synchronized void seatAt(int id) {
        if (!tables.containsKey(id) || parties.putIfAbsent(id, new Service()) != null) {
            throw new IllegalStateException("Unavailable");
        }
    }

    private Service party(int table) {
        Service party = parties.get(table);
        if (party == null) {
            throw new IllegalArgumentException("No guests");
        }
        return party;
    }

    public synchronized void order(int table, Dish item) {
        party(table).pending.add(item);
    }

    public synchronized Dish serve(int table) {
        Service party = party(table);
        Dish dish = party.pending.remove();
        party.served.add(dish);
        return dish;
    }

    public synchronized Bill checkout(int table) {
        Service party = party(table);
        if (!party.pending.isEmpty()) {
            throw new IllegalStateException("Pending items");
        }
        parties.remove(table);
        return new Bill(table, party.served);
    }

    public synchronized KitchenState state(int table) {
        var p = parties.get(table);
        if (p == null) {
            return KitchenState.VACANT;
        }
        if (!p.pending.isEmpty()) {
            return KitchenState.COOKING;
        }
        return p.served.isEmpty() ? KitchenState.SEATED : KitchenState.SERVED;
    }
}
