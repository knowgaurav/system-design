package com.systemdesign.concurrency.blockingqueue;

import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.IntFunction;

public final class BlockingQueueTest {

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
        manyToMany();
        nonBlockingAndInterrupted();
        System.out.println("Passed 2 checks for BlockingQueue");
    }

    private static void manyToMany() throws Exception {
        var q = new BlockingQueue<Integer>(1);
        var received = ConcurrentHashMap.<Integer>newKeySet();
        race(160, i -> () -> {
            if (i < 80) q.put(i);
            else check(received.add(q.take()));
        });
        check(received.size() == 80 && q.remainingCapacity() == 1);
    }

    private static void nonBlockingAndInterrupted() throws Exception {
        var q = new BlockingQueue<String>(1);
        check(q.poll() == null && q.offer("a") && !q.offer("b"));
        Thread.currentThread().interrupt();
        try {
            q.put("c");
            throw new AssertionError();
        } catch (InterruptedException expected) {
            check(q.peek().equals("a") && q.take().equals("a") && q.size() == 0);
        }
    }
}
