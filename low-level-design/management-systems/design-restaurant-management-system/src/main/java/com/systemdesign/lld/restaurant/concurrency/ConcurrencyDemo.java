package com.systemdesign.lld.restaurant.concurrency;

import com.systemdesign.lld.restaurant.RestaurantManagementSystemFacade;
import com.systemdesign.lld.restaurant.extensions.Discount;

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
        competingHosts();
        System.out.println("Verified competingHosts");
    }

    public static void competingHosts() {
        var r = new RestaurantManagementSystemFacade(Map.of(1, 4), Discount.NONE);
        var seated = new AtomicInteger();
        race(
                16,
                i -> {
                    try {
                        r.book("A" + i, 1, Instant.EPOCH, Instant.MAX);
                        seated.incrementAndGet();
                    } catch (IllegalStateException busy) {
                    }
                });
        check(seated.get() == 1, "seated.get()==1");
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
