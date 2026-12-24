package com.systemdesign.lld.taskscheduler.concurrency;

import com.systemdesign.lld.taskscheduler.extensions.DurableQueue;
import com.systemdesign.lld.taskscheduler.strategies.OneTimeSchedulingStrategy;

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
        singleClaim();
        System.out.println("Verified singleClaim");
    }

    public static void singleClaim() {
        var q = new DurableQueue();
        var n = new AtomicInteger();
        q.bind("X", n::incrementAndGet);
        q.add("X", Instant.EPOCH, 1, 0, new OneTimeSchedulingStrategy());
        race(20, i -> q.runOne(Instant.EPOCH));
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
