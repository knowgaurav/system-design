package com.systemdesign.lld.ridehailing.concurrency;

import com.systemdesign.lld.ridehailing.RideSharingService;
import com.systemdesign.lld.ridehailing.models.Location;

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
        dispatchRace();
        System.out.println("Verified dispatchRace");
    }

    public static void dispatchRace() {
        var s = new RideSharingService();
        var a = new Location(0, 0);
        var b = new Location(1, 0);
        s.online("D", a);
        var n = new AtomicInteger();
        race(
                12,
                i -> {
                    try {
                        s.request("u" + i, a, b);
                        n.incrementAndGet();
                    } catch (IllegalStateException busy) {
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
