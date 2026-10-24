package com.systemdesign.concurrency.lockfreequeue;

import java.util.concurrent.atomic.AtomicReference;

final class Node<T> {
    final AtomicReference<Node<T>> next = new AtomicReference<>();
    final T value;

    Node(T value) {
        this.value = value;
    }
}
