package com.systemdesign.lld.ratelimiter.concurrency;

import com.systemdesign.lld.ratelimiter.strategies.TokenBucketStrategy;

import java.time.Duration;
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
        refillRace();
        System.out.println("Verified refillRace");
    }

    public static void refillRace() {
        var bucket = new TokenBucketStrategy(5, Duration.ofSeconds(1));
        var n = new AtomicInteger();
        race(
                32,
                i -> {
                    if (bucket.allow("one", 0)) {
                        n.incrementAndGet();
                    }
                });
        check(n.get() == 5, "n.get()==5");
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
