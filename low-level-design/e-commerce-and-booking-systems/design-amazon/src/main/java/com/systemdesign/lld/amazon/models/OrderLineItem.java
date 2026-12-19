package com.systemdesign.lld.amazon.models;

public record OrderLineItem(String sku, long unitPrice, int quantity) {
    public long total() {
        return Math.multiplyExact(unitPrice, quantity);
    }
}
