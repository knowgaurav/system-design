package com.systemdesign.lld.auction.concurrency;

import com.systemdesign.lld.auction.models.Auction;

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
        competingBids();
        System.out.println("Verified competingBids");
    }

    public static void competingBids() {
        var a = new Auction("seller", 1, Instant.MAX);
        race(
                32,
                i -> {
                    try {
                        a.bid("u" + i, i + 1, Instant.EPOCH);
                    } catch (IllegalArgumentException outbid) {
                    }
                });
        check(
                a.close(Instant.MAX).orElseThrow().amount() == 32,
                "a.close(Instant.MAX).orElseThrow().amount()==32");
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
