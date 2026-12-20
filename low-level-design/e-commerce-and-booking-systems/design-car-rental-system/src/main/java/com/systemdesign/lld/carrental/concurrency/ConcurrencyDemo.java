package com.systemdesign.lld.carrental.concurrency;

import com.systemdesign.lld.carrental.CarRentalSystem;
import com.systemdesign.lld.carrental.models.Location;

import java.time.LocalDate;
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
        onePickup();
        System.out.println("Verified onePickup");
    }

    public static void onePickup() {
        var f = new CarRentalSystem();
        f.register("x", 100);
        var site = new Location("A");
        f.transfer("x", site);
        var r = f.book("x", "A", LocalDate.EPOCH, LocalDate.EPOCH.plusDays(2));
        var n = new AtomicInteger();
        race(
                12,
                i -> {
                    try {
                        f.pickup(r.id(), site, LocalDate.EPOCH);
                        n.incrementAndGet();
                    } catch (IllegalStateException taken) {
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
