package com.systemdesign.lld.searchengine.concurrency;

import com.systemdesign.lld.searchengine.SearchEngine;
import com.systemdesign.lld.searchengine.strategies.scoring.ScoringStrategy;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntConsumer;

public final class ConcurrencyDemo {
    public static void main(String[] args) {
        parallelIndexing();
        System.out.println("Verified parallelIndexing");
    }

    public static void parallelIndexing() {
        var engine = new SearchEngine();
        race(
                40,
                i -> {
                    engine.index("doc" + i, "shared data");
                    check(
                            engine.page("\"shared data\"", ScoringStrategy.BM25, 0, 100).size() > 0,
                            "Missing posting");
                });
        check(
                engine.search("shared", true, 50).size() == 40,
                "engine.search(\"shared\",true,50).size()==40");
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
