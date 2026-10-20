package com.systemdesign.concurrency.trafficlight;

import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntFunction;

public final class TrafficLightTest {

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
        oneCarAtATime();
        failedSwitch();
        System.out.println("Passed 2 checks for TrafficLight");
    }

    private static void oneCarAtATime() throws Exception {
        var light = new TrafficLight();
        var active = new AtomicInteger();
        var state = new AtomicInteger(1);
        race(60, i -> () -> {
            int road = i % 2 + 1;
            light.carArrived(road, () -> check(state.getAndSet(road) != road), () -> {
                check(active.incrementAndGet() == 1 && state.get() == road);
                active.decrementAndGet();
            });
        });
        check(active.get() == 0);
    }

    private static void failedSwitch() throws Exception {
        var light = new TrafficLight();
        try {
            light.carArrived(2, () -> { throw new IllegalStateException(); }, () -> check(false));
            throw new AssertionError();
        } catch (IllegalStateException expected) {
            var changes = new AtomicInteger();
            race(1, i -> () -> light.carArrived(2, changes::incrementAndGet, () -> check(changes.get() == 1)));
        }
    }
}
