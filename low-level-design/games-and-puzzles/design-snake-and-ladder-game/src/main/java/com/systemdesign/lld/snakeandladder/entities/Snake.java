package com.systemdesign.lld.snakeandladder.entities;

public record Snake(int from, int to) implements BoardEntity {
    public Snake {
        if (from <= to) {
            throw new IllegalArgumentException("Snake goes down");
        }
    }
}
