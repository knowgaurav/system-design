package com.systemdesign.concurrency.zeroevenodd;

public final class ZeroEvenOddTest {

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Invariant failed");
    }

    public static void main(String[] args) throws Exception {
        emptySequence();
        competingWorkers();
        System.out.println("Passed 2 checks for ZeroEvenOdd");
    }

    private static void emptySequence() throws Exception {
        check(ZeroEvenOddDemo.render(0).isEmpty());
    }

    private static void competingWorkers() throws Exception {
        for (int n : new int[] {1, 2, 15, 101}) {
            String expected = java.util.stream.IntStream.rangeClosed(1, n).mapToObj(x -> "0" + x)
                        .collect(java.util.stream.Collectors.joining());
            check(ZeroEvenOddDemo.render(n).equals(expected));
        }
    }
}
