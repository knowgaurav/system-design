package com.systemdesign.concurrency.threadsafecache;

import java.time.Duration;
import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.IntFunction;

public final class ThreadSafeCacheTest {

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
        exactDeadline();
        refreshDuringSweep();
        System.out.println("Passed 2 checks for ThreadSafeCache");
    }

    private static void exactDeadline() throws Exception {
        var now = new AtomicLong();
        try (var c = new ThreadSafeCache<Integer, Integer>(now::get)) {
            c.put(1, 10, Duration.ofNanos(2));
            c.put(2, 20, Duration.ofNanos(5));
            now.set(2);
            check(c.get(1) == null && c.get(2) == 20 && c.size() == 1);
        }
    }

    private static void refreshDuringSweep() throws Exception {
        var now = new AtomicLong();
        try (var c = new ThreadSafeCache<Integer, Integer>(now::get)) {
            c.put(1, 1, Duration.ofNanos(1));
            now.incrementAndGet();
            race(40, i -> () -> {
                if (i % 2 == 0) c.sweep();
                else c.put(1, 2, Duration.ofDays(1));
            });
            check(c.get(1) == 2 && c.size() == 1);
        }
    }
}
