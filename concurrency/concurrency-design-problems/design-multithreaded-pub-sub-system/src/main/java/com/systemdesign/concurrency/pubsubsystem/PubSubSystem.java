package com.systemdesign.concurrency.pubsubsystem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.Consumer;

public final class PubSubSystem<T> implements AutoCloseable {
    private final Map<String, Map<String, Subscriber<T>>> topics = new HashMap<>();
    private final ExecutorService delivery = Executors.newVirtualThreadPerTaskExecutor();
    private final int capacity;
    private boolean closed;

    public PubSubSystem(int capacity) {
        if (capacity < 1) throw new IllegalArgumentException();
        this.capacity = capacity;
    }

    public synchronized boolean createTopic(String topic) {
        ensureOpen();
        return topics.putIfAbsent(topic, new HashMap<>()) == null;
    }

    public synchronized boolean deleteTopic(String topic) {
        return topics.remove(topic) != null;
    }

    public synchronized boolean subscribe(String topic, String id, Consumer<T> handler) {
        ensureOpen();
        return subscribers(topic).putIfAbsent(id, new Subscriber<>(handler)) == null;
    }

    public synchronized boolean unsubscribe(String topic, String id) {
        return subscribers(topic).remove(id) != null;
    }

    public synchronized CompletionStage<Void> publish(String topic, T message) {
        ensureOpen();
        var targets = subscribers(topic).values();
        for (var s : targets) {
            if (s.pending() >= capacity) throw new RejectedExecutionException("subscriber full");
        }
        var receipts = new ArrayList<CompletableFuture<Void>>();
        for (var s : targets) receipts.add(s.enqueue(message, delivery));
        return CompletableFuture.allOf(receipts.toArray(CompletableFuture<?>[]::new)).minimalCompletionStage();
    }

    private Map<String, Subscriber<T>> subscribers(String topic) {
        var result = topics.get(topic);
        if (result == null) throw new IllegalArgumentException("unknown topic");
        return result;
    }

    private void ensureOpen() {
        if (closed) throw new IllegalStateException("closed");
    }

    @Override
    public void close() {
        synchronized (this) {
            closed = true;
            topics.clear();
        }
        delivery.close();
    }
}
