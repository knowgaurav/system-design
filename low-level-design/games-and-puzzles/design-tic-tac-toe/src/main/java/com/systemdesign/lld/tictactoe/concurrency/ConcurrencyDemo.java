package com.systemdesign.lld.tictactoe.concurrency;

import com.systemdesign.lld.tictactoe.entities.Game;
import com.systemdesign.lld.tictactoe.enums.Symbol;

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
        oneMovePerTurn();
        System.out.println("Verified oneMovePerTurn");
    }

    public static void oneMovePerTurn() {
        var m = new Game(4);
        var accepted = new AtomicInteger();
        race(
                16,
                i -> {
                    try {
                        m.move(Symbol.X, i / 4, i % 4);
                        accepted.incrementAndGet();
                    } catch (IllegalStateException wrongTurn) {
                    }
                });
        check(accepted.get() == 1, "accepted.get()==1");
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
