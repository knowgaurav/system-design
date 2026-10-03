package com.systemdesign.concurrency.foobar;

public final class FooBarTest {

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Invariant failed");
    }

    public static void main(String[] args) throws Exception {
        emptySequence();
        competingWorkers();
        System.out.println("Passed 2 checks for FooBar");
    }

    private static void emptySequence() throws Exception {
        check(FooBarDemo.render(0).isEmpty());
    }

    private static void competingWorkers() throws Exception {
        for (int n : new int[] {1, 2, 15, 101}) {
            String expected = "foobar".repeat(n);
            check(FooBarDemo.render(n).equals(expected));
        }
    }
}
