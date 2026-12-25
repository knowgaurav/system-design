package com.systemdesign.lld.versioncontrol.concurrency;

import com.systemdesign.lld.versioncontrol.VersionControlSystem;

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
        commitRace();
        System.out.println("Verified commitRace");
    }

    public static void commitRace() {
        var r = new VersionControlSystem();
        var wins = new AtomicInteger();
        race(
                24,
                i -> {
                    try {
                        r.commit(0, "a", "v" + i, "edit");
                        wins.incrementAndGet();
                    } catch (IllegalStateException stale) {
                    }
                });
        check(wins.get() == 1 && r.history().size() == 2, "wins.get()==1&&r.history().size()==2");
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
