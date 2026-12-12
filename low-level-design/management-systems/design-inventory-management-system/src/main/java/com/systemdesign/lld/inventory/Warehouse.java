package com.systemdesign.lld.inventory;

import com.systemdesign.lld.inventory.extensions.Reservation;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Available stock excludes open reservations. Fulfillment consumes a hold once. */
public final class Warehouse {
    private final Map<String, Integer> onHand = new HashMap<>();
    private final Map<String, Integer> held = new HashMap<>();
    private final Map<Long, Reservation> holds = new HashMap<>();
    private long sequence;

    public synchronized void receive(String sku, int units) {
        if (sku.isBlank() || units <= 0) {
            throw new IllegalArgumentException("Invalid delivery");
        }
        onHand.merge(sku, units, Math::addExact);
    }

    public synchronized int available(String sku) {
        return onHand.getOrDefault(sku, 0) - held.getOrDefault(sku, 0);
    }

    public synchronized Reservation reserve(String sku, int units) {
        if (units < 1) {
            throw new IllegalArgumentException("Invalid quantity");
        }
        if (units > available(sku)) {
            throw new IllegalStateException("Insufficient stock");
        }
        var hold = new Reservation(++sequence, sku, units);
        holds.put(hold.id(), hold);
        held.merge(sku, units, Integer::sum);
        return hold;
    }

    public synchronized void cancel(long id) {
        release(id);
    }

    public synchronized void ship(long id) {
        var hold = release(id);
        onHand.merge(hold.sku(), -hold.units(), Integer::sum);
    }

    private Reservation release(long id) {
        var hold = holds.remove(id);
        if (hold == null) {
            throw new IllegalArgumentException("Unknown reservation");
        }
        held.merge(hold.sku(), -hold.units(), Integer::sum);
        return hold;
    }

    public synchronized List<String> lowStock(int threshold) {
        return onHand.keySet().stream().filter(s -> available(s) <= threshold).sorted().toList();
    }
}
