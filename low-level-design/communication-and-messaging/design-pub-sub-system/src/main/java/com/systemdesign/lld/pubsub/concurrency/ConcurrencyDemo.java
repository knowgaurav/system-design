package com.systemdesign.lld.pubsub.concurrency;

import com.systemdesign.lld.pubsub.extensions.Journal;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntConsumer;

public final class ConcurrencyDemo {
    public static void main(String[] args) {
        partitionRace();
        System.out.println("Verified partitionRace");
    }

    public static void partitionRace() {
        var journal = new Journal(4);
        race(40, i -> journal.append("news", "same", "item" + i));
        check(
                journal.poll("a", Math.floorMod("same".hashCode(), 4), m -> true, m -> true, 0)
                        == 40,
                "journal.poll(\"a\",Math.floorMod(\"same\".hashCode(),4),m->true,m->true,0)==40");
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
