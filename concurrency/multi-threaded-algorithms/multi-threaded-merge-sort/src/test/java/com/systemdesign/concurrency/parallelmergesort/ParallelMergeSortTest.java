package com.systemdesign.concurrency.parallelmergesort;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.IntFunction;

public final class ParallelMergeSortTest {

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
        matchesJdkSort();
        independentSorts();
        System.out.println("Passed 2 checks for ParallelMergeSort");
    }

    private static void matchesJdkSort() throws Exception {
        var rng = new java.util.Random(42);
        for (int n : new int[] {0, 1, 2, 31, 32, 33, 10003}) {
            int[] data = rng.ints(n, -100, 100).toArray();
            var expected = data.clone();
            Arrays.sort(expected);
            ParallelMergeSort.sort(data, 4, 32);
            check(Arrays.equals(data, expected));
        }
    }

    private static void independentSorts() throws Exception {
        race(6, i -> () -> {
            int[] data = {i, -1, 0, Integer.MIN_VALUE, Integer.MAX_VALUE};
            ParallelMergeSort.sort(data, 2, 1);
            check(Arrays.equals(data, new int[] {Integer.MIN_VALUE, -1, 0, i, Integer.MAX_VALUE}));
        });
    }
}
