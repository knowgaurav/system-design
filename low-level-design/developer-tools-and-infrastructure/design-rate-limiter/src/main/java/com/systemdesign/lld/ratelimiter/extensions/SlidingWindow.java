package com.systemdesign.lld.ratelimiter.extensions;

import com.systemdesign.lld.ratelimiter.strategies.RateLimitingStrategy;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

public final class SlidingWindow implements RateLimitingStrategy {
    private final Map<String, Deque<Long>> entries = new HashMap<>();
    private final int capacity;
    private final long window;

    public SlidingWindow(int capacity, Duration duration) {
        if (capacity < 1 || !duration.isPositive()) {
            throw new IllegalArgumentException();
        }
        this.capacity = capacity;
        window = duration.toNanos();
    }

    public synchronized boolean allow(String key, long now) {
        var q = entries.computeIfAbsent(key, k -> new ArrayDeque<>());
        while (!q.isEmpty() && now - q.element() >= window) {
            q.remove();
        }
        if (q.size() >= capacity) {
            return false;
        }
        q.add(now);
        return true;
    }
}
