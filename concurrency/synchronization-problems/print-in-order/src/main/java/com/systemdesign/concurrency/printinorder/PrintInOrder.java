package com.systemdesign.concurrency.printinorder;

import java.util.concurrent.CountDownLatch;

public final class PrintInOrder {
    private final CountDownLatch firstDone = new CountDownLatch(1);
    private final CountDownLatch secondDone = new CountDownLatch(1);

    public void first(Runnable action) {
        action.run();
        firstDone.countDown();
    }

    public void second(Runnable action) throws InterruptedException {
        firstDone.await();
        action.run();
        secondDone.countDown();
    }

    public void third(Runnable action) throws InterruptedException {
        secondDone.await();
        action.run();
    }
}
