package com.systemdesign.lld.snakeandladder.entities;

import java.util.Random;
import java.util.function.IntSupplier;

public record Dice(int count, Random random) implements IntSupplier {
    public Dice {
        if (count < 1 || count > 100) {
            throw new IllegalArgumentException();
        }
    }

    public int getAsInt() {
        return random.ints(count, 1, 7).sum();
    }
}
