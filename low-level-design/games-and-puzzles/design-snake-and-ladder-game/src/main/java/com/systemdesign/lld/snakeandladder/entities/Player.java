package com.systemdesign.lld.snakeandladder.entities;

public record Player(String name) {
    public Player {
        if (name.isBlank()) {
            throw new IllegalArgumentException();
        }
    }
}
