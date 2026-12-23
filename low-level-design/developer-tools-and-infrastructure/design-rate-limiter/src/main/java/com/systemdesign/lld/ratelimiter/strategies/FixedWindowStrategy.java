package com.systemdesign.lld.ratelimiter.strategies;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

public final class FixedWindowStrategy implements RateLimitingStrategy {
    private record Window(long slot, int used) {}

    private final Map<String, Window> data = new HashMap<>();
    private final int max;
    private final long nanos;

    public FixedWindowStrategy(int max, Duration window) {
        if (max <= 0 || !window.isPositive()) {
            throw new IllegalArgumentException();
        }
        this.max = max;
        nanos = window.toNanos();
    }

    public synchronized boolean allow(String key, long now) {
        long slot = Math.floorDiv(now, nanos);
        var old = data.get(key);
        int used = old == null || slot != old.slot ? 0 : old.used;
        if (used >= max) {
            return false;
        }
        data.put(key, new Window(slot, used + 1));
        return true;
    }
}
