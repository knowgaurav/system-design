package com.systemdesign.lld.parkinglot.concurrency;

import com.systemdesign.lld.parkinglot.enums.VehicleSize;
import com.systemdesign.lld.parkinglot.extensions.ParkingGarage;
import com.systemdesign.lld.parkinglot.extensions.Tariff;

import java.time.Instant;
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
        singleExit();
        System.out.println("Verified singleExit");
    }

    public static void singleExit() {
        var lot = new ParkingGarage(100, Tariff.STANDARD);
        lot.add("A", VehicleSize.CAR, 0);
        var t = lot.enter("P", VehicleSize.CAR, Instant.EPOCH, false);
        var exits = new AtomicInteger();
        race(
                24,
                i -> {
                    try {
                        lot.exit(t, Instant.EPOCH, 0);
                        exits.incrementAndGet();
                    } catch (IllegalArgumentException closed) {
                    }
                });
        check(exits.get() == 1 && lot.free() == 1, "exits.get()==1&&lot.free()==1");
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
