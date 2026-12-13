package com.systemdesign.lld.stackoverflow.concurrency;

import com.systemdesign.lld.stackoverflow.StackOverflowService;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntConsumer;

public final class ConcurrencyDemo {
    public static void main(String[] args) {
        parallelVotes();
        System.out.println("Verified parallelVotes");
    }

    public static void parallelVotes() {
        var f = new StackOverflowService();
        long q = f.ask("A", "Title", Set.of());
        long a = f.answer(q, "B", "Y");
        race(40, i -> f.vote(q, a, "u" + i, 1));
        check(
                f.points("B") == 400 && f.answers(q).getFirst().score() == 40,
                "f.points(\"B\")==400&&f.answers(q).getFirst().score()==40");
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
