package com.systemdesign.concurrency.readerswriters;

import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public final class ReadersWriters {
    private final ReentrantReadWriteLock gate = new ReentrantReadWriteLock(true);

    public void read(Runnable action) throws InterruptedException {
        runLocked(gate.readLock(), action);
    }

    public void write(Runnable action) throws InterruptedException {
        runLocked(gate.writeLock(), action);
    }

    private void runLocked(Lock lock, Runnable action) throws InterruptedException {
        lock.lockInterruptibly();
        try {
            action.run();
        } finally {
            lock.unlock();
        }
    }
}
