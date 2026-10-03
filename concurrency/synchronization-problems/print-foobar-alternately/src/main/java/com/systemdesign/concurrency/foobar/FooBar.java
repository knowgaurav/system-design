package com.systemdesign.concurrency.foobar;

import java.util.concurrent.Semaphore;

public final class FooBar {
    private final int n;

    public FooBar(int n) {
        if (n < 0) throw new IllegalArgumentException("negative count");
        this.n = n;
    }

    private final Semaphore fooTurn = new Semaphore(1);
    private final Semaphore barTurn = new Semaphore(0);

    public void foo(Runnable print) throws InterruptedException {
        repeat(fooTurn, barTurn, print);
    }

    public void bar(Runnable print) throws InterruptedException {
        repeat(barTurn, fooTurn, print);
    }

    private void repeat(Semaphore mine, Semaphore next, Runnable print) throws InterruptedException {
        for (int i = 0; i < n; i++) {
            mine.acquire();
            print.run();
            next.release();
        }
    }
}
