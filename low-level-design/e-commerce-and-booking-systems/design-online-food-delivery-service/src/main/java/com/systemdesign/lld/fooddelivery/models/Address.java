package com.systemdesign.lld.fooddelivery.models;

public record Address(int x, int y) {
    public long distance(Address to) {
        return Math.abs((long) x - to.x) + Math.abs((long) y - to.y);
    }
}
