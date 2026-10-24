package com.systemdesign.concurrency.lockfreequeue;

import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.IntFunction;

public final class LockFreeQueueTest {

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
        manyProducersAndConsumers();
        sentinelMoves();
        System.out.println("Passed 2 checks for LockFreeQueue");
    }

    private static void manyProducersAndConsumers() throws Exception {
        var q = new LockFreeQueue<Integer>();
        var seen = ConcurrentHashMap.<Integer>newKeySet();
        race(100, i -> () -> {
            for (int j = 0; j < 20; j++) {
                q.enqueue(i * 20 + j);
                Integer item = q.dequeue();
                check(item != null && seen.add(item));
            }
        });
        check(q.isEmpty() && seen.size() == 2000);
    }

    private static void sentinelMoves() throws Exception {
        var q = new LockFreeQueue<Integer>();
        check(q.dequeue() == null);
        q.enqueue(2);
        q.enqueue(1);
        check(q.dequeue() == 2 && q.dequeue() == 1 && q.isEmpty());
    }
}
