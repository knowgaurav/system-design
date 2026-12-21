package com.systemdesign.lld.fooddelivery.models;

public record OrderItem(MenuItem item, int units) {
    public long total() {
        return (long) units * item.price();
    }
}
