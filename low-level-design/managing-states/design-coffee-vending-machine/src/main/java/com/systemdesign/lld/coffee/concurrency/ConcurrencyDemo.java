package com.systemdesign.lld.coffee.concurrency;

import com.systemdesign.lld.coffee.CoffeeVendingMachine;
import com.systemdesign.lld.coffee.extensions.Recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntConsumer;

public final class ConcurrencyDemo {
    public static void main(String[] args) {
        stockRace();
        System.out.println("Verified stockRace");
    }

    public static void stockRace() {
        var m = new CoffeeVendingMachine();
        m.add(new Recipe("Tea", 2, Map.of("leaf", 1)));
        m.refill("leaf", 20);
        race(
                40,
                i -> {
                    if (i % 2 == 0) {
                        m.brew("Tea", 2);
                    } else {
                        m.refill("leaf", 2);
                    }
                });
        check(m.remaining("leaf") == 40, "m.remaining(\"leaf\")==40");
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
