package com.systemdesign.concurrency.zeroevenodd;

import java.util.concurrent.Semaphore;
import java.util.function.IntConsumer;

public final class ZeroEvenOdd {
    private final int n;

    public ZeroEvenOdd(int n) {
        if (n < 0) throw new IllegalArgumentException("negative count");
        this.n = n;
    }

    private final Semaphore zeros = new Semaphore(1);
    private final Semaphore odds = new Semaphore(0);
    private final Semaphore evens = new Semaphore(0);

    public void zero(IntConsumer print) throws InterruptedException {
        for (long value = 1; value <= n; value++) {
            zeros.acquire();
            print.accept(0);
            (value % 2 == 0 ? evens : odds).release();
        }
    }

    public void even(IntConsumer print) throws InterruptedException {
        numbers(2, evens, print);
    }

    public void odd(IntConsumer print) throws InterruptedException {
        numbers(1, odds, print);
    }

    private void numbers(int first, Semaphore gate, IntConsumer print) throws InterruptedException {
        for (long value = first; value <= n; value += 2) {
            gate.acquire();
            print.accept((int) value);
            zeros.release();
        }
    }
}
