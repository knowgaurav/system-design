package com.systemdesign.lld.inventory.observers;

import com.systemdesign.lld.inventory.models.StockMovement;

import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

public final class LowStockAlertObserver implements InventoryObserver {
    private final Queue<StockMovement> events = new ConcurrentLinkedQueue<>();

    public void reorder(StockMovement request) {
        events.add(request);
    }

    public Optional<StockMovement> next() {
        return Optional.ofNullable(events.poll());
    }
}
