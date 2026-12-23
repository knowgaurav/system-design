package com.systemdesign.lld.ratelimiter.strategies;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

public final class TokenBucketStrategy implements RateLimitingStrategy {
    private record Bucket(long time, double tokens) {}

    private final Map<String, Bucket> data = new HashMap<>();
    private final int capacity;
    private final double perNano;

    public TokenBucketStrategy(int capacity, Duration duration) {
        if (capacity < 1 || !duration.isPositive()) {
            throw new IllegalArgumentException();
        }
        this.capacity = capacity;
        perNano = (double) capacity / duration.toNanos();
    }

    public synchronized boolean allow(String key, long now) {
        var b = data.getOrDefault(key, new Bucket(now, capacity));
        double available = Math.min(capacity, b.tokens + Math.max(0, now - b.time) * perNano);
        boolean accepted = available >= 1;
        data.put(key, new Bucket(now, available - (accepted ? 1 : 0)));
        return accepted;
    }
}
