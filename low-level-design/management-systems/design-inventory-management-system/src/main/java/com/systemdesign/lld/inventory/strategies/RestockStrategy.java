package com.systemdesign.lld.inventory;

interface RestockStrategy {
    boolean shouldRestock(String productId, int currentQuantity);
    int getRestockQuantity(String productId);
}
