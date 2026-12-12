package com.systemdesign.lld.inventory;

interface InventoryObserver {
    void onStockUpdated(String warehouseId, String productId, int newQuantity);
    void onStockMovement(StockMovement movement);
}
