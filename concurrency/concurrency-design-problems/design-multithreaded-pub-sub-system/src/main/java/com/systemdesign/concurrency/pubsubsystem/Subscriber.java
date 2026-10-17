package com.systemdesign.concurrency.pubsubsystem;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.function.Consumer;

final class Subscriber<T> {
    private final Consumer<T> handler;
    private final Deque<Delivery<T>> queue = new ArrayDeque<>();
    private boolean draining;

    Subscriber(Consumer<T> handler) {
        this.handler = Objects.requireNonNull(handler);
    }

    synchronized int pending() {
        return queue.size();
    }

    synchronized CompletableFuture<Void> enqueue(T value, ExecutorService pool) {
        var receipt = new CompletableFuture<Void>();
        queue.addLast(new Delivery<>(value, receipt));
        if (!draining) {
            draining = true;
            pool.execute(this::drain);
        }
        return receipt;
    }

    private void drain() {
        while (true) {
            Delivery<T> next;
            synchronized (this) {
                next = queue.peekFirst();
                if (next == null) {
                    draining = false;
                    return;
                }
            }
            Throwable error = null;
            try {
                handler.accept(next.value());
            } catch (Throwable failure) {
                error = failure;
            }
            synchronized (this) {
                queue.removeFirst();
            }
            if (error == null) next.receipt().complete(null);
            else next.receipt().completeExceptionally(error);
        }
    }

    private record Delivery<T>(T value, CompletableFuture<Void> receipt) {}
}
