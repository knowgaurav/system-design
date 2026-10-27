package com.systemdesign.concurrency.parallelmergesort;

import java.util.concurrent.ForkJoinPool;

public final class ParallelMergeSort {
    private ParallelMergeSort() {}

    public static void sort(int[] values, int workers, int cutoff) {
        if (workers <= 0 || cutoff < 1) throw new IllegalArgumentException();
        if (values.length < 2) return;
        try (var pool = new ForkJoinPool(workers)) {
            pool.invoke(new SortTask(values, new int[values.length], 0, values.length, cutoff));
        }
    }
}
