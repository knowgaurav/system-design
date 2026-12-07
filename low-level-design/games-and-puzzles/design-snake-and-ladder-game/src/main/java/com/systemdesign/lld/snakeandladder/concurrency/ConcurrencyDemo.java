package com.systemdesign.lld.snakeandladder.concurrency;

import com.systemdesign.lld.snakeandladder.Game;
import com.systemdesign.lld.snakeandladder.entities.Board;
import com.systemdesign.lld.snakeandladder.extensions.Turn;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntConsumer;

public final class ConcurrencyDemo {
    public static void main(String[] args) {
        parallelTurns();
        System.out.println("Verified parallelTurns");
    }

    public static void parallelTurns() {
        var game = new Game(new Board(100, Map.of()), List.of("a", "b"), () -> 1);
        var seen = ConcurrentHashMap.<Turn>newKeySet();
        race(32, i -> seen.add(game.play()));
        check(
                seen.size() == 32 && game.play().from() == 16,
                "seen.size()==32&&game.play().from()==16");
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
