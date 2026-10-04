package com.systemdesign.concurrency.fizzbuzz;

import java.util.function.IntConsumer;

public final class FizzBuzz {
    private final int n;

    public FizzBuzz(int n) {
        if (n < 0) throw new IllegalArgumentException("negative count");
        this.n = n;
    }

    private long current = 1;

    public void fizz(Runnable print) throws InterruptedException {
        emit(1, ignored -> print.run());
    }

    public void buzz(Runnable print) throws InterruptedException {
        emit(2, ignored -> print.run());
    }

    public void fizzbuzz(Runnable print) throws InterruptedException {
        emit(3, ignored -> print.run());
    }

    public void number(IntConsumer print) throws InterruptedException {
        emit(0, print);
    }

    private int role() {
        return (current % 3 == 0 ? 1 : 0) + (current % 5 == 0 ? 2 : 0);
    }

    private synchronized void emit(int owner, IntConsumer print) throws InterruptedException {
        while (current <= n) {
            while (current <= n && role() != owner) wait();
            if (current > n) return;
            print.accept((int) current++);
            notifyAll();
        }
    }
}
