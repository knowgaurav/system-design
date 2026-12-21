package com.systemdesign.lld.fooddelivery.concurrency;

import com.systemdesign.lld.fooddelivery.FoodDeliveryService;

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
        limitedStock();
        System.out.println("Verified limitedStock");
    }

    public static void limitedStock() {
        var s = new FoodDeliveryService();
        s.menu("X", Map.of("a", 10));
        s.supply("X", "a", 3);
        var n = new AtomicInteger();
        race(
                12,
                i -> {
                    try {
                        s.place("A", "X", Map.of("a", 1));
                        n.incrementAndGet();
                    } catch (IllegalStateException sold) {
                    }
                });
        check(n.get() == 3, "n.get()==3");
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
