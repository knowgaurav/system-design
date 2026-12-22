package com.systemdesign.lld.logging.concurrency;

import com.systemdesign.lld.logging.AsyncLogProcessor;
import com.systemdesign.lld.logging.entities.LogMessage;
import com.systemdesign.lld.logging.enums.LogLevel;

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
        shutdownDrain();
        System.out.println("Verified shutdownDrain");
    }

    public static void shutdownDrain() {
        var count = new AtomicInteger();
        var async = new AsyncLogProcessor(e -> count.incrementAndGet());
        try (async) {
            race(100, i -> async.append(new LogMessage(Instant.EPOCH, LogLevel.INFO, "entry" + i)));
        }
        check(count.get() == 100, "count.get()==100");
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
