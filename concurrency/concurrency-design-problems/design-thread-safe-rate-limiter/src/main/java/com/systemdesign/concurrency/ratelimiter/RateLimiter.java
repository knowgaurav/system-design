package com.systemdesign.concurrency.ratelimiter;

import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

public final class RateLimiter {
    private final ConcurrentHashMap<String, TokenBucket> clients = new ConcurrentHashMap<>();
    private final int capacity;
    private final double rate;
    private final LongSupplier clock;

    public RateLimiter(int capacity, double perSecond, LongSupplier clock) {
        if (capacity < 1 || !Double.isFinite(perSecond) || perSecond <= 0) {
            throw new IllegalArgumentException();
        }
        this.capacity = capacity;
        this.rate = perSecond;
        this.clock = Objects.requireNonNull(clock);
    }

    public boolean tryAcquire(String client, int permits) {
        if (permits < 1) throw new IllegalArgumentException();
        if (permits > capacity) return false;
        var bucket = clients.computeIfAbsent(client, id -> new TokenBucket(capacity, rate, clock));
        return bucket.take(permits);
    }

    public double available(String client) {
        var bucket = clients.get(client);
        return bucket == null ? capacity : bucket.available();
    }
}
