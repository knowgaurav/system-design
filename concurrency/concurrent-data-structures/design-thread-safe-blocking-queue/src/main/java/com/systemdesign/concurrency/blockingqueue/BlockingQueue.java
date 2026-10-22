package com.systemdesign.concurrency.blockingqueue;

import java.util.ArrayDeque;
import java.util.Objects;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

public final class BlockingQueue<T> {
    private final ReentrantLock lock = new ReentrantLock(true);
    private final Condition space = lock.newCondition();
    private final Condition data = lock.newCondition();
    private final ArrayDeque<T> queue = new ArrayDeque<>();
    private final int capacity;

    public BlockingQueue(int capacity) {
        if (capacity < 1) throw new IllegalArgumentException();
        this.capacity = capacity;
    }

    public void put(T item) throws InterruptedException {
        Objects.requireNonNull(item);
        lock.lockInterruptibly();
        try {
            while (queue.size() == capacity) space.await();
            append(item);
        } finally {
            lock.unlock();
        }
    }

    public T take() throws InterruptedException {
        lock.lockInterruptibly();
        try {
            while (queue.isEmpty()) data.await();
            return remove();
        } finally {
            lock.unlock();
        }
    }

    public boolean offer(T item) {
        Objects.requireNonNull(item);
        lock.lock();
        try {
            if (queue.size() == capacity) return false;
            append(item);
            return true;
        } finally {
            lock.unlock();
        }
    }

    public T poll() {
        lock.lock();
        try {
            return queue.isEmpty() ? null : remove();
        } finally {
            lock.unlock();
        }
    }

    private void append(T item) {
        queue.addLast(item);
        data.signal();
    }

    private T remove() {
        T head = queue.removeFirst();
        space.signal();
        return head;
    }

    public T peek() {
        lock.lock();
        try {
            return queue.peekFirst();
        } finally {
            lock.unlock();
        }
    }

    public int size() {
        lock.lock();
        try {
            return queue.size();
        } finally {
            lock.unlock();
        }
    }

    public int remainingCapacity() {
        return capacity - size();
    }
}
