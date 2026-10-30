package com.systemdesign.concurrency.parallelarraymapper;

import java.util.ArrayList;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.function.IntUnaryOperator;

public final class ParallelArrayMapper {
    public int[] map(int[] values, int workers, IntUnaryOperator transform)
            throws InterruptedException, ExecutionException {
        if (workers < 1) throw new IllegalArgumentException();
        Objects.requireNonNull(transform);
        int[] result = new int[values.length];
        if (values.length == 0) return result;
        var jobs = new WorkIndex(values.length);
        int count = Math.min(values.length, workers);
        try (var pool = Executors.newFixedThreadPool(count)) {
            var tasks = new ArrayList<Callable<Void>>();
            for (int i = 0; i < count; i++) {
                tasks.add(() -> {
                    for (int j = jobs.claim(); j >= 0; j = jobs.claim()) {
                        try {
                            result[j] = transform.applyAsInt(values[j]);
                        } catch (RuntimeException | Error failure) {
                            jobs.fail(failure);
                            break;
                        }
                    }
                    return null;
                });
            }
            for (var task : pool.invokeAll(tasks)) task.get();
        }
        jobs.rethrow();
        return result;
    }

    private static final class WorkIndex {
        private final int length;
        private int next;
        private Throwable error;

        WorkIndex(int length) {
            this.length = length;
        }

        synchronized int claim() {
            return error != null || next == length ? -1 : next++;
        }

        synchronized void fail(Throwable failure) {
            if (error == null) error = failure;
        }

        void rethrow() {
            if (error instanceof RuntimeException e) throw e;
            if (error instanceof Error e) throw e;
        }
    }
}
