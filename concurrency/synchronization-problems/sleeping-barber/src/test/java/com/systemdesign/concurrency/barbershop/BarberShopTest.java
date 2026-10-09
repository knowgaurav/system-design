package com.systemdesign.concurrency.barbershop;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntFunction;

public final class BarberShopTest {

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
        fullWaitingRoom();
        multipleBarbers();
        System.out.println("Passed 2 checks for BarberShop");
    }

    private static void fullWaitingRoom() throws Exception {
        try (var shop = new BarberShop(1, 1)) {
            var open = new CompletableFuture<Void>();
            var order = new ArrayList<Integer>();
            var first = shop.visit(() -> {
                open.join();
                order.add(1);
            }).orElseThrow();
            Future<?> next;
            try {
                next = shop.visit(() -> order.add(2)).orElseThrow();
                check(shop.visit(() -> order.add(3)).isEmpty());
            } finally {
                open.complete(null);
            }
            first.get();
            next.get();
            check(order.equals(List.of(1, 2)));
        }
    }

    private static void multipleBarbers() throws Exception {
        try (var shop = new BarberShop(40, 2)) {
            var done = new AtomicInteger();
            race(40, i -> () -> shop.visit(done::incrementAndGet).orElseThrow().get());
            check(done.get() == 40);
        }
    }
}
