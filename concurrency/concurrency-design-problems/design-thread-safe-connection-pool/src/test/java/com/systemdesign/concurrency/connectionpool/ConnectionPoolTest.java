package com.systemdesign.concurrency.connectionpool;

import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.IntFunction;

public final class ConnectionPoolTest {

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
        exclusiveLeases();
        closeAndDoubleRelease();
        System.out.println("Passed 2 checks for ConnectionPool");
    }

    private static void exclusiveLeases() throws Exception {
        try (var p = new ConnectionPool(3)) {
            var owners = ConcurrentHashMap.<Integer>newKeySet();
            race(80, i -> () -> {
                int id = p.acquire(5000);
                check(id >= 0 && owners.add(id));
                check(owners.remove(id));
                p.release(id);
            });
            check(owners.isEmpty() && p.available() == 3);
        }
    }

    private static void closeAndDoubleRelease() throws Exception {
        var p = new ConnectionPool(1);
        int id = p.acquire(0);
        check(id == 0 && p.acquire(0) == -1);
        p.close();
        p.release(id);
        try {
            p.release(id);
            throw new AssertionError();
        } catch (IllegalArgumentException expected) {
            check(p.available() == 0);
        }
        try {
            p.acquire(0);
            throw new AssertionError();
        } catch (IllegalStateException expected) {
            check(p.available() == 0);
        }
    }
}
