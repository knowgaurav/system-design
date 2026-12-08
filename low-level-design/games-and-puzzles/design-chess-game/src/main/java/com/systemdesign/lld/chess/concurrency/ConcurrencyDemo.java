package com.systemdesign.lld.chess.concurrency;

import com.systemdesign.lld.chess.extensions.ChessSession;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntConsumer;

public final class ConcurrencyDemo {
    public static void main(String[] args) {
        parallelSessions();
        System.out.println("Verified parallelSessions");
    }

    public static void parallelSessions() {
        race(
                16,
                i -> {
                    var game = new ChessSession(Duration.ofMinutes(1), () -> 0L);
                    game.play(i % 2 == 0 ? "e2e4" : "d2d4");
                    check(
                            game.position().pieceAt("e4") == (i % 2 == 0 ? 'P' : '.'),
                            "session state leaked");
                });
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
