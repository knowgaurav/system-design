package com.systemdesign.concurrency.boundedbuffer;

import java.util.ArrayDeque;
import java.util.Objects;
import java.util.concurrent.Semaphore;

public final class BoundedBuffer<T> {
    private final Semaphore spaces;
    private final Semaphore items = new Semaphore(0, true);
    private final ArrayDeque<T> buffer = new ArrayDeque<>();

    public BoundedBuffer(int capacity) {
        if (capacity <= 0) throw new IllegalArgumentException();
        spaces = new Semaphore(capacity, true);
    }

    public void produce(T value) throws InterruptedException {
        Objects.requireNonNull(value);
        spaces.acquire();
        synchronized (buffer) {
            buffer.addLast(value);
        }
        items.release();
    }

    public T consume() throws InterruptedException {
        items.acquire();
        T value;
        synchronized (buffer) {
            value = buffer.removeFirst();
        }
        spaces.release();
        return value;
    }

    public int size() {
        synchronized (buffer) {
            return buffer.size();
        }
    }
}
