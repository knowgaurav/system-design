package com.systemdesign.concurrency.ratelimiter;

import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.IntFunction;

public final class RateLimiterTest {

    @FunctionalInterface
    interface Job {
        void run() throws Exception;
    }

    static void race(int count, IntFunction<Job> jobs) throws Exception {
        var ready = new CountDownLatch(count);
        var start = new CountDownLatch(1);
        var pool = Executors.newVirtualThreadPerTaskExecutor();
        var results = new ArrayList<Future<Void>>();
        try {
            for (int i = 0; i < count; i++) {
                Job job = jobs.apply(i);
                results.add(pool.submit(() -> {
                    ready.countDown();
                    start.await();
                    job.run();
                    return null;
                }));
            }
            if (!ready.await(10, TimeUnit.SECONDS)) throw new TimeoutException("startup");
            start.countDown();
            for (var result : results) result.get(10, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
            if (!pool.awaitTermination(5, TimeUnit.SECONDS)) throw new TimeoutException("worker exit");
        }
    }

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Invariant failed");
    }

    public static void main(String[] args) throws Exception {
        oneBurst();
        fractionalRefill();
        System.out.println("Passed 2 checks for RateLimiter");
    }

    private static void oneBurst() throws Exception {
        var limiter = new RateLimiter(10, 1, () -> 0);
        var wins = new AtomicInteger();
        race(80, i -> () -> {
            if (limiter.tryAcquire("A", 1)) wins.incrementAndGet();
        });
        check(wins.get() == 10 && limiter.available("A") == 0 && limiter.tryAcquire("B", 10));
    }

    private static void fractionalRefill() throws Exception {
        var time = new AtomicLong();
        var limiter = new RateLimiter(2, 2, time::get);
        check(limiter.tryAcquire("A", 2));
        time.set(250_000_000);
        check(!limiter.tryAcquire("A", 1));
        time.set(500_000_000);
        check(limiter.tryAcquire("A", 1));
        time.set(9_000_000_000L);
        check(limiter.available("A") == 2);
    }
}
