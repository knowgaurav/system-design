package com.systemdesign.concurrency.ratelimiter;

import java.util.function.LongSupplier;

final class TokenBucket {
    private final int capacity;
    private final double rate;
    private final LongSupplier clock;
    private double tokens;
    private long last;

    TokenBucket(int capacity, double rate, LongSupplier clock) {
        this.capacity = capacity;
        this.rate = rate;
        this.clock = clock;
        tokens = capacity;
        last = clock.getAsLong();
    }

    synchronized double available() {
        long now = clock.getAsLong();
        long elapsed = now - last;
        if (elapsed > 0) {
            tokens = Math.min(capacity, tokens + elapsed / 1e9 * rate);
            last = now;
        }
        return tokens;
    }

    synchronized boolean take(int amount) {
        if (available() < amount) return false;
        tokens -= amount;
        return true;
    }
}
