package com.systemdesign.concurrency.lockfreequeue;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

public final class LockFreeQueue<T> {
    private final AtomicReference<Node<T>> head = new AtomicReference<>(new Node<>(null));
    private final AtomicReference<Node<T>> tail = new AtomicReference<>(head.get());

    public void enqueue(T value) {
        var node = new Node<>(Objects.requireNonNull(value));
        while (true) {
            var last = tail.get();
            var next = last.next.get();
            if (last != tail.get()) continue;
            if (next != null) {
                tail.compareAndSet(last, next);
            } else if (last.next.compareAndSet(null, node)) {
                // Linking makes the element visible. Any thread can finish advancing tail.
                tail.compareAndSet(last, node);
                return;
            }
        }
    }

    public T dequeue() {
        while (true) {
            var dummy = head.get();
            var last = tail.get();
            var next = dummy.next.get();
            if (head.get() != dummy) continue;
            if (next == null) return null;
            if (dummy == last) {
                tail.compareAndSet(last, next);
            } else if (head.compareAndSet(dummy, next)) {
                return next.value;
            }
        }
    }

    public boolean isEmpty() {
        return head.get().next.get() == null;
    }
}
