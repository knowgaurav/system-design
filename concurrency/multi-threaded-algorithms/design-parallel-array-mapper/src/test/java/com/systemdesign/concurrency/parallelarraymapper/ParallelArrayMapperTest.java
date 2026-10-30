package com.systemdesign.concurrency.parallelarraymapper;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicIntegerArray;

public final class ParallelArrayMapperTest {

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Invariant failed");
    }

    public static void main(String[] args) throws Exception {
        indexOwnership();
        firstFailureStopsClaims();
        emptyInput();
        System.out.println("Passed 3 checks for ParallelArrayMapper");
    }

    private static void indexOwnership() throws Exception {
        var data = java.util.stream.IntStream.range(0, 200).toArray();
        var seen = new AtomicIntegerArray(data.length);
        int[] result = new ParallelArrayMapper().map(data, 4, x -> {
            check(seen.incrementAndGet(x) == 1);
            return x * 2;
        });
        for (int i = 0; i < data.length; i++) check(result[i] == 2 * i && seen.get(i) == 1);
    }

    private static void firstFailureStopsClaims() throws Exception {
        var error = new IllegalArgumentException();
        var calls = new AtomicInteger();
        try {
            new ParallelArrayMapper().map(new int[] {1, 2, 3}, 1, x -> {
                calls.incrementAndGet();
                throw error;
            });
            throw new AssertionError();
        } catch (IllegalArgumentException e) {
            check(e == error && calls.get() == 1);
        }
    }

    private static void emptyInput() throws Exception {
        check(new ParallelArrayMapper().map(new int[0], 4, x -> { throw new AssertionError(); }).length == 0);
    }
}
