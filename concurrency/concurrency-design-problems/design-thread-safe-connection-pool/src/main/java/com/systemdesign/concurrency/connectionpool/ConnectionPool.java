package com.systemdesign.concurrency.connectionpool;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;

public final class ConnectionPool implements AutoCloseable {
    private final ArrayDeque<Integer> free = new ArrayDeque<>();
    private final Set<Integer> leased = new HashSet<>();
    private boolean closed;

    public ConnectionPool(int capacity) {
        if (capacity <= 0) throw new IllegalArgumentException();
        for (int i = 0; i < capacity; i++) free.add(i);
    }

    public synchronized int acquire(long timeoutMs) throws InterruptedException {
        if (timeoutMs < 0) throw new IllegalArgumentException();
        long remaining = TimeUnit.MILLISECONDS.toNanos(timeoutMs);
        long deadline = System.nanoTime() + remaining;
        while (!closed && free.isEmpty()) {
            if (remaining <= 0) return -1;
            TimeUnit.NANOSECONDS.timedWait(this, remaining);
            remaining = deadline - System.nanoTime();
        }
        if (closed) throw new IllegalStateException("pool closed");
        int id = free.removeFirst();
        leased.add(id);
        return id;
    }

    public synchronized void release(int id) {
        if (!leased.remove(id)) throw new IllegalArgumentException("not leased");
        if (!closed) free.addLast(id);
        notifyAll();
    }

    public synchronized int available() {
        return free.size();
    }

    @Override
    public synchronized void close() {
        closed = true;
        free.clear();
        notifyAll();
    }
}
