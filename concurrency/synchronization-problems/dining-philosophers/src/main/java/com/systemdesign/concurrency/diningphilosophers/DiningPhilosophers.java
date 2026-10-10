package com.systemdesign.concurrency.diningphilosophers;

import java.util.Arrays;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantLock;

public final class DiningPhilosophers {
    private final ReentrantLock[] forks;

    public DiningPhilosophers(int count) {
        if (count < 2) throw new IllegalArgumentException();
        forks = new ReentrantLock[count];
        Arrays.setAll(forks, i -> new ReentrantLock(true));
    }

    public void eat(int id, Runnable meal) throws InterruptedException {
        Objects.checkIndex(id, forks.length);
        int neighbor = (id + 1) % forks.length;
        var first = forks[Math.min(id, neighbor)];
        var second = forks[Math.max(id, neighbor)];
        first.lockInterruptibly();
        try {
            second.lockInterruptibly();
            try {
                meal.run();
            } finally {
                second.unlock();
            }
        } finally {
            first.unlock();
        }
    }
}
