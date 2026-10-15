package com.systemdesign.concurrency.deferredcallbackexecutor;

import java.util.ArrayList;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntFunction;

public final class DeferredCallbackExecutorTest {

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
        earlierDeadlineAndCancellation();
        concurrentRegistration();
        runningCannotCancel();
        System.out.println("Passed 3 checks for DeferredCallbackExecutor");
    }

    private static void earlierDeadlineAndCancellation() throws Exception {
        try (var timer = new DeferredCallbackExecutor()) {
            var calls = new AtomicInteger();
            var later = timer.schedule(calls::incrementAndGet, 60_000);
            long start = System.nanoTime();
            timer.schedule(calls::incrementAndGet, 2).await();
            check(System.nanoTime() - start >= 2_000_000L);
            check(later.cancel() && !later.cancel() && calls.get() == 1);
        }
    }

    private static void concurrentRegistration() throws Exception {
        try (var timer = new DeferredCallbackExecutor()) {
            var count = new AtomicInteger();
            race(50, i -> () -> {
                var ticket = timer.schedule(count::incrementAndGet, 0);
                ticket.await();
                check(!ticket.cancel());
            });
            check(count.get() == 50);
        }
    }

    private static void runningCannotCancel() throws Exception {
        try (var timer = new DeferredCallbackExecutor()) {
            var started = new CountDownLatch(1);
            var finish = new CompletableFuture<Void>();
            var ticket = timer.schedule(() -> {
                started.countDown();
                finish.join();
            }, 0);
            try {
                check(started.await(5, TimeUnit.SECONDS) && !ticket.cancel());
            } finally {
                finish.complete(null);
            }
            ticket.await();
        }
    }
}
