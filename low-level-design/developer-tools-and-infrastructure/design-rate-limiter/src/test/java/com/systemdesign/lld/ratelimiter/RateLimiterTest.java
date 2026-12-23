package com.systemdesign.lld.ratelimiter;

import java.util.*;
import java.util.concurrent.*;

public class RateLimiterTest {
    public static void main(String[] args) throws Exception {
        if (!RateLimiterTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var strategy = new FixedWindowStrategy(3, 60);
        var count = new java.util.concurrent.atomic.AtomicInteger();
        race(16, () -> {
            if (strategy.allowRequest("A")) count.incrementAndGet();
        });
        assert count.get() == 3;
        assert strategy.allowRequest("B");
        System.out.println("Passed — Concurrent quota and client isolation");
    }

    private static void race(int size, Runnable action) throws Exception {
        var ready = new CountDownLatch(size);
        var start = new CountDownLatch(1);
        try (var workers = Executors.newVirtualThreadPerTaskExecutor()) {
            var results = new ArrayList<Future<?>>();
            for (int i = 0; i < size; i++) {
                results.add(workers.submit(() -> {
                    ready.countDown();
                    start.await(10, TimeUnit.SECONDS);
                    action.run();
                    return null;
                }));
            }
            if (!ready.await(5, TimeUnit.SECONDS)) throw new AssertionError("Workers unavailable");
            start.countDown();
            for (var result : results) result.get(10, TimeUnit.SECONDS);
        }
    }
}
