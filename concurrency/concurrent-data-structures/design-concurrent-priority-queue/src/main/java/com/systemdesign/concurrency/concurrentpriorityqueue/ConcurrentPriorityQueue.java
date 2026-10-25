package com.systemdesign.concurrency.concurrentpriorityqueue;

import java.util.PriorityQueue;

public final class ConcurrentPriorityQueue<T extends Comparable<? super T>> {
    private final PriorityQueue<T> heap = new PriorityQueue<>();

    public synchronized void insert(T item) {
        heap.add(item);
    }

    public synchronized T extractMin() {
        return heap.poll();
    }

    public synchronized T peek() {
        return heap.peek();
    }

    public synchronized int size() {
        return heap.size();
    }

    public synchronized boolean isEmpty() {
        return heap.isEmpty();
    }

    public synchronized void clear() {
        heap.clear();
    }
}
