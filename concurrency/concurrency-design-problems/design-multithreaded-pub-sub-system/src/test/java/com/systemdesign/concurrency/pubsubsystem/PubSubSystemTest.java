package com.systemdesign.concurrency.pubsubsystem;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.IntFunction;

public final class PubSubSystemTest {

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
        consistentDeliveryOrder();
        backpressure();
        System.out.println("Passed 2 checks for PubSubSystem");
    }

    private static void consistentDeliveryOrder() throws Exception {
        try (var broker = new PubSubSystem<Integer>(100)) {
            broker.createTopic("x");
            var a = new ArrayList<Integer>();
            var b = new ArrayList<Integer>();
            broker.subscribe("x", "a", a::add);
            broker.subscribe("x", "b", b::add);
            race(60, i -> () -> broker.publish("x", i).toCompletableFuture().get());
            check(a.equals(b) && new HashSet<>(a).size() == 60);
            check(broker.unsubscribe("x", "b"));
            broker.publish("x", 99).toCompletableFuture().get();
            check(b.size() == 60 && a.getLast() == 99 && broker.deleteTopic("x"));
        }
    }

    private static void backpressure() throws Exception {
        try (var broker = new PubSubSystem<String>(1)) {
            var gate = new CompletableFuture<Void>();
            broker.createTopic("x");
            broker.subscribe("x", "slow", x -> gate.join());
            var first = broker.publish("x", "one");
            try {
                broker.publish("x", "two");
                throw new AssertionError();
            } catch (RejectedExecutionException expected) {
                check(!first.toCompletableFuture().isDone());
            } finally {
                gate.complete(null);
            }
            first.toCompletableFuture().get();
        }
    }
}
