package com.systemdesign.lld.ridehailing.models;

public record Location(int x, int y) {
    public long distance(Location other) {
        return Math.abs((long) x - other.x) + Math.abs((long) y - other.y);
    }
}
