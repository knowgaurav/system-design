package com.systemdesign.lld.shoppingcart.concurrency;

import com.systemdesign.lld.shoppingcart.ShoppingCartService;
import com.systemdesign.lld.shoppingcart.models.Product;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntConsumer;

public final class ConcurrencyDemo {
    public static void main(String[] args) {
        cartRace();
        System.out.println("Verified cartRace");
    }

    public static void cartRace() {
        var s = new ShoppingCartService(Instant.EPOCH, Duration.ofDays(1));
        race(30, i -> s.add(new Product("x", 1), 1, Instant.EPOCH));
        check(
                s.checkout(List.of(), Instant.EPOCH) == 30,
                "s.checkout(List.of(),Instant.EPOCH)==30");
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
