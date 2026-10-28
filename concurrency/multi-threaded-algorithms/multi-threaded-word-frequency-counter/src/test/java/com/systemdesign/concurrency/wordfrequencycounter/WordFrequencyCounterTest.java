package com.systemdesign.concurrency.wordfrequencycounter;

import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.IntFunction;

public final class WordFrequencyCounterTest {

    @FunctionalInterface
    interface Job {
        void run() throws Exception;
    }

    static void race(int count, IntFunction<Job> jobs) throws Exception {
        var ready = new CountDownLatch(count);
        var start = new CountDownLatch(1);
        var pool = Executors.newVirtualThreadPerTaskExecutor();
        var results = new ArrayList<Future<Void>>();
        try {
            for (int i = 0; i < count; i++) {
                Job job = jobs.apply(i);
                results.add(pool.submit(() -> {
                    ready.countDown();
                    start.await();
                    job.run();
                    return null;
                }));
            }
            if (!ready.await(10, TimeUnit.SECONDS)) throw new TimeoutException("startup");
            start.countDown();
            for (var result : results) result.get(10, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
            if (!pool.awaitTermination(5, TimeUnit.SECONDS)) throw new TimeoutException("worker exit");
        }
    }

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Invariant failed");
    }

    public static void main(String[] args) throws Exception {
        caseAndBoundaries();
        matchesSequentialCounts();
        System.out.println("Passed 2 checks for WordFrequencyCounter");
    }

    private static void caseAndBoundaries() throws Exception {
        var counter = new WordFrequencyCounter();
        check(counter.countWords("é É, co-op...42", 4).equals(Map.of("é", 2L, "co", 1L, "op", 1L, "42", 1L)));
        check(counter.countWords(" ... ", 1).isEmpty());
        String word = "a".repeat(50000);
        check(counter.countWords(word, 8).equals(Map.of(word, 1L)));
    }

    private static void matchesSequentialCounts() throws Exception {
        var counter = new WordFrequencyCounter();
        String input = "One two two THREE three three! ".repeat(1200);
        var expected = Map.of("one", 1200L, "two", 2400L, "three", 3600L);
        race(4, i -> () -> check(counter.countWords(input, i + 1).equals(expected)));
    }
}
