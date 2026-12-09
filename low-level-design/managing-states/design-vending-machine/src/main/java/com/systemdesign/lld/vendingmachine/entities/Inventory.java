package com.systemdesign.lld.vendingmachine.entities;

import com.systemdesign.lld.vendingmachine.VendingMachine;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class Inventory {
    private final Map<String, Item> catalog = new TreeMap<>();

    public synchronized void refill(VendingMachine machine, Item item, int count) {
        machine.stock(item.name(), item.price(), count);
        catalog.put(item.name(), item);
    }

    public synchronized List<Item> items() {
        return List.copyOf(catalog.values());
    }
}
