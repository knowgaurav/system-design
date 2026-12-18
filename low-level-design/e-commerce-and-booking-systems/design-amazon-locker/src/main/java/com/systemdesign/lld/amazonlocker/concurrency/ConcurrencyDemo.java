package com.systemdesign.lld.amazonlocker.concurrency;

import com.systemdesign.lld.amazonlocker.enums.LockerSize;
import com.systemdesign.lld.amazonlocker.models.LockerSystem;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntConsumer;

public final class ConcurrencyDemo {
    public static void main(String[] args) {
        allocationRace();
        System.out.println("Verified allocationRace");
    }

    public static void allocationRace() {
        var hub = new LockerSystem(Map.of("A", LockerSize.LARGE), Duration.ofDays(1));
        var n = new AtomicInteger();
        race(
                20,
                i -> {
                    try {
                        hub.store("p" + i, LockerSize.SMALL, Instant.EPOCH);
                        n.incrementAndGet();
                    } catch (IllegalStateException full) {
                    }
                });
        check(n.get() == 1, "n.get()==1");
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
