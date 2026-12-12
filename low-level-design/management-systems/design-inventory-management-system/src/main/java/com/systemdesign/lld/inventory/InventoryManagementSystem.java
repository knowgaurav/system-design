package com.systemdesign.lld.inventory;

import com.systemdesign.lld.inventory.extensions.Sourcing;
import com.systemdesign.lld.inventory.models.StockMovement;
import com.systemdesign.lld.inventory.observers.InventoryObserver;
import com.systemdesign.lld.inventory.strategies.ThresholdRestockStrategy;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CopyOnWriteArrayList;

public final class InventoryManagementSystem {

    private final Map<String, Warehouse> sites = new TreeMap<>();
    private final List<StockMovement> log = new ArrayList<>();
    private final Set<StockMovement> orders = new LinkedHashSet<>();
    private final int min, batch;
    private final Sourcing strategy;

    public InventoryManagementSystem(int minimum, int batch, Sourcing strategy) {
        if (minimum < 0 || batch < 1) {
            throw new IllegalArgumentException();
        }
        min = minimum;
        this.batch = batch;
        this.strategy = strategy;
    }

    public synchronized int count(String site, String sku) {
        return sites.containsKey(site) ? sites.get(site).available(sku) : 0;
    }

    public synchronized void receive(String site, String sku, int n) {
        sites.computeIfAbsent(site, k -> new Warehouse()).receive(sku, n);
        orders.remove(new StockMovement(site, sku, batch, "supplier"));
        log.add(new StockMovement(site, sku, n, "receipt"));
    }

    public synchronized void remove(String site, String sku, int n) {
        if (n <= 0 || count(site, sku) < n) {
            throw new IllegalStateException("Stock unavailable");
        }
        var inv = sites.get(site);
        inv.ship(inv.reserve(sku, n).id());
        log.add(new StockMovement(site, sku, -n, "issue"));
        if (new ThresholdRestockStrategy(min).needed(count(site, sku))) {
            var order = new StockMovement(site, sku, batch, "supplier");
            if (orders.add(order)) {
                notifications.add(order);
            }
        }
    }

    public synchronized String transfer(String target, String sku, int n) {
        if (target.isBlank() || n < 1) {
            throw new IllegalArgumentException();
        }
        Math.addExact(count(target, sku), n);
        String source =
                sites.keySet().stream()
                        .filter(s -> !s.equals(target) && count(s, sku) >= n)
                        .min(Comparator.comparingInt(s -> strategy.cost(s, count(s, sku))))
                        .orElseThrow(() -> new IllegalStateException("No source"));
        remove(source, sku, n);
        receive(target, sku, n);
        log.add(new StockMovement(source, sku, 0, "transfer to " + target));
        return source;
    }

    public synchronized List<StockMovement> history(String sku) {
        return log.stream().filter(e -> e.sku().equals(sku)).toList();
    }

    public synchronized List<StockMovement> reorders() {
        return List.copyOf(orders);
    }

    private final List<InventoryObserver> observers = new CopyOnWriteArrayList<>();

    public void observe(InventoryObserver listener) {
        observers.add(listener);
    }

    private final Queue<StockMovement> notifications = new ArrayDeque<>();

    public void notifySuppliers() {
        List<StockMovement> due;
        synchronized (this) {
            due = List.copyOf(notifications);
            notifications.clear();
        }
        for (var order : due) {
            for (var listener : observers) {
                listener.reorder(order);
            }
        }
    }
}
