package com.systemdesign.concurrency.unisexbathroom;

import java.util.Objects;
import java.util.concurrent.locks.ReentrantLock;

public final class UnisexBathroom {
    public enum Group { MEN, WOMEN }

    private final ReentrantLock line = new ReentrantLock(true);
    private final int capacity;
    private Group active;
    private int inside;

    public UnisexBathroom(int capacity) {
        if (capacity < 1) throw new IllegalArgumentException();
        this.capacity = capacity;
    }

    public void use(Group group, Runnable visit) throws InterruptedException {
        Objects.requireNonNull(group);
        line.lockInterruptibly();
        try {
            enter(group);
        } finally {
            line.unlock();
        }
        try {
            visit.run();
        } finally {
            leave();
        }
    }

    private synchronized void enter(Group group) throws InterruptedException {
        while (inside == capacity || (inside > 0 && active != group)) wait();
        active = group;
        inside++;
    }

    private synchronized void leave() {
        if (--inside == 0) active = null;
        notifyAll();
    }
}
