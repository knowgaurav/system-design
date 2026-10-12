package com.systemdesign.concurrency.printinorder;

public final class PrintInOrderTest {

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Invariant failed");
    }

    public static void main(String[] args) throws Exception {
        reverseSubmission();
        interruptedWait();
        System.out.println("Passed 2 checks for PrintInOrder");
    }

    private static void reverseSubmission() throws Exception {
        for (int i = 0; i < 40; i++) check(PrintInOrderDemo.runOnce().equals("123"));
    }

    private static void interruptedWait() throws Exception {
        var order = new PrintInOrder();
        Thread.currentThread().interrupt();
        try {
            order.second(() -> check(false));
            throw new AssertionError();
        } catch (InterruptedException expected) {
            check(!Thread.currentThread().isInterrupted());
        }
    }
}
