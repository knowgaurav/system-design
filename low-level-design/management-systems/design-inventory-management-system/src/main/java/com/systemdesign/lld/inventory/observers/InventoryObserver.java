package com.systemdesign.lld.inventory.observers;

import com.systemdesign.lld.inventory.models.StockMovement;

@FunctionalInterface
public interface InventoryObserver {
    void reorder(StockMovement order);
}
