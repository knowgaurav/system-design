package com.systemdesign.lld.ratelimiter.service;

import com.systemdesign.lld.ratelimiter.strategies.RateLimitingStrategy;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.LongSupplier;

/** Exact sliding window per key. The time source supplies monotonic nanoseconds. */
public final class RateLimiterService {
    private final Map<String, Deque<Long>> requests = new HashMap<>();
    private final int limit;
    private final long window;
    private final LongSupplier ticker;

    public RateLimiterService(int limit, Duration window, LongSupplier ticker) {
        if (limit < 1 || !window.isPositive()) {
            throw new IllegalArgumentException("Invalid quota");
        }
        this.limit = limit;
        this.window = window.toNanos();
        this.ticker = Objects.requireNonNull(ticker);
    }

    private void expire(Deque<Long> queue, long now) {
        while (!queue.isEmpty() && now - queue.getFirst() >= window) {
            queue.removeFirst();
        }
    }

    public synchronized boolean allow(String key) {
        if (key.isBlank()) {
            throw new IllegalArgumentException("Missing key");
        }
        long now = ticker.getAsLong();
        var queue = requests.computeIfAbsent(key, k -> new ArrayDeque<>());
        expire(queue, now);
        if (queue.size() >= limit) {
            return false;
        }
        queue.addLast(now);
        return true;
    }

    public synchronized void prune() {
        long now = ticker.getAsLong();
        requests.values()
                .removeIf(
                        queue -> {
                            expire(queue, now);
                            return queue.isEmpty();
                        });
    }

    private final Map<String, RateLimitingStrategy> tiers = new HashMap<>(),
            overrides = new HashMap<>();
    private final Map<String, String> members = new HashMap<>();

    public synchronized void tier(String name, RateLimitingStrategy strategy) {
        tiers.put(name, Objects.requireNonNull(strategy));
    }

    public synchronized void assign(String user, String tier) {
        if (!tiers.containsKey(tier)) {
            throw new IllegalArgumentException();
        }
        members.put(user, tier);
    }

    public synchronized void configure(String user, RateLimitingStrategy strategy) {
        overrides.put(user, Objects.requireNonNull(strategy));
    }

    public synchronized boolean request(String user) {
        var policy = overrides.getOrDefault(user, tiers.get(members.get(user)));
        return policy == null ? allow(user) : policy.allow(user, ticker.getAsLong());
    }
}
