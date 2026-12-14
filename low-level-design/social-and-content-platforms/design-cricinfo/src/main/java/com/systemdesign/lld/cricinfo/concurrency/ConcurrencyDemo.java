package com.systemdesign.lld.cricinfo.concurrency;

import com.systemdesign.lld.cricinfo.CricInfoService;
import com.systemdesign.lld.cricinfo.models.Ball;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntConsumer;

public final class ConcurrencyDemo {
    public static void main(String[] args) {
        parallelMatches();
        System.out.println("Verified parallelMatches");
    }

    public static void parallelMatches() {
        var games = new CricInfoService();
        race(
                20,
                i -> {
                    games.start("m" + i, "A", "B", () -> 1);
                    games.ball("m" + i, "P", "Q", new Ball(2, true, false));
                });
        check(
                games.career("P").runs() == 40 && games.feed("m0").size() == 1,
                "games.career(\"P\").runs()==40&&games.feed(\"m0\").size()==1");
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
