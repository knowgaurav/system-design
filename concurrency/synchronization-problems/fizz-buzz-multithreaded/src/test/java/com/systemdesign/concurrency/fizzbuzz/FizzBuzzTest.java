package com.systemdesign.concurrency.fizzbuzz;

public final class FizzBuzzTest {

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Invariant failed");
    }

    public static void main(String[] args) throws Exception {
        emptySequence();
        competingWorkers();
        System.out.println("Passed 2 checks for FizzBuzz");
    }

    private static void emptySequence() throws Exception {
        check(FizzBuzzDemo.render(0).isEmpty());
    }

    private static void competingWorkers() throws Exception {
        for (int n : new int[] {1, 2, 15, 101}) {
            String expected = java.util.stream.IntStream.rangeClosed(1, n)
                        .mapToObj(x -> (x % 15 == 0 ? "fizzbuzz" : x % 3 == 0 ? "fizz" : x % 5 == 0 ? "buzz" : x) + " ")
                        .collect(java.util.stream.Collectors.joining());
            check(FizzBuzzDemo.render(n).equals(expected));
        }
    }
}
