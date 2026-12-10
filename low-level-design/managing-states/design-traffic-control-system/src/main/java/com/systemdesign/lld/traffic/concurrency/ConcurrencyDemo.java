package com.systemdesign.lld.traffic.concurrency;

import com.systemdesign.lld.traffic.TrafficControlSystem;
import com.systemdesign.lld.traffic.enums.LightColor;
import com.systemdesign.lld.traffic.extensions.Timing;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntConsumer;

public final class ConcurrencyDemo {
    public static void main(String[] args) {
        observerRace();
        System.out.println("Verified observerRace");
    }

    public static void observerRace() {
        var x = new TrafficControlSystem(8, 2, 2, Timing.FIXED);
        var count = new AtomicInteger();
        x.observe(
                s -> {
                    check(s.north() == LightColor.RED || s.east() == LightColor.RED, "Conflict");
                    count.incrementAndGet();
                });
        race(
                32,
                i -> {
                    x.observe(s -> {});
                    x.tick();
                });
        check(count.get() == 32, "count.get()==32");
    }

    private static void race(int workers, IntConsumer action) {
        var start = new CountDownLatch(1);
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<Void>> jobs = new ArrayList<>();
            for (int i = 0; i < workers; i++) {
                int id = i;
                jobs.add(
                        pool.submit(
                                () -> {
                                    start.await();
                                    action.accept(id);
                                    return null;
                                }));
            }
            start.countDown();
            for (var job : jobs) {
                job.get(10, TimeUnit.SECONDS);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError(e);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
