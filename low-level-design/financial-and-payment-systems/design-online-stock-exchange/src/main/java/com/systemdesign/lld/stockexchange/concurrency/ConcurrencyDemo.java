package com.systemdesign.lld.stockexchange.concurrency;

import com.systemdesign.lld.stockexchange.StockBrokerageSystem;
import com.systemdesign.lld.stockexchange.builder.OrderBuilder;
import com.systemdesign.lld.stockexchange.exceptions.InsufficientStockException;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntConsumer;

public final class ConcurrencyDemo {
    public static void main(String[] args) {
        oversell();
        System.out.println("Verified oversell");
    }

    public static void oversell() {
        var b = new StockBrokerageSystem();
        var a = b.open("A", 100);
        b.quote("X", 100);
        b.place(new OrderBuilder("A", "X").buy(1).build());
        race(
                20,
                i -> {
                    try {
                        b.place(new OrderBuilder("A", "X").sell(1).build());
                    } catch (InsufficientStockException sold) {
                    }
                });
        check(a.cash() == 100 && a.units("X") == 0, "a.cash()==100&&a.units(\"X\")==0");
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
