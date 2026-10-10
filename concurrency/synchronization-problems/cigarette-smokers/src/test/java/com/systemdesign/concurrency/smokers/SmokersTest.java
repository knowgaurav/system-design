package com.systemdesign.concurrency.smokers;

public final class SmokersTest {

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Invariant failed");
    }

    public static void main(String[] args) throws Exception {
        matchingPairs();
        rejectDuplicates();
        System.out.println("Passed 2 checks for Smokers");
    }

    private static void matchingPairs() throws Exception {
        check(SmokersDemo.play(40).equals("012".repeat(40)));
    }

    private static void rejectDuplicates() throws Exception {
        try {
            new Smokers().place(Smokers.Ingredient.PAPER, Smokers.Ingredient.PAPER);
            throw new AssertionError();
        } catch (IllegalArgumentException expected) {
            check(SmokersDemo.play(1).equals("012"));
        }
    }
}
