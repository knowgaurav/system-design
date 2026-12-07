package com.systemdesign.lld.snakeandladder.entities;

public record Ladder(int from, int to) implements BoardEntity {
    public Ladder {
        if (from >= to) {
            throw new IllegalArgumentException("Ladder goes up");
        }
    }
}
