package com.systemdesign.lld.pubsub;

import com.systemdesign.lld.pubsub.extensions.Subscription;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/** Publish uses a subscriber snapshot so handlers can change subscriptions safely. */
public final class PubSubService<T> {
    private final Map<String, Map<Long, Consumer<T>>> topics = new HashMap<>();
    private long sequence;

    public synchronized Subscription subscribe(String topic, Consumer<T> subscriber) {
        if (topic.isBlank()) {
            throw new IllegalArgumentException("Missing topic");
        }
        Objects.requireNonNull(subscriber);
        long id = ++sequence;
        topics.computeIfAbsent(topic, k -> new LinkedHashMap<>()).put(id, subscriber);
        return () -> unsubscribe(topic, id);
    }

    private synchronized void unsubscribe(String topic, long id) {
        var handlers = topics.get(topic);
        if (handlers == null) {
            return;
        }
        handlers.remove(id);
        if (handlers.isEmpty()) {
            topics.remove(topic);
        }
    }

    /** Return failures to the publisher after attempting every handler. */
    public List<RuntimeException> publish(String topic, T message) {
        List<Consumer<T>> snapshot;
        synchronized (this) {
            snapshot = List.copyOf(topics.getOrDefault(topic, Map.of()).values());
        }
        var failures = new ArrayList<RuntimeException>();
        for (var handler : snapshot) {
            try {
                handler.accept(message);
            } catch (RuntimeException failure) {
                failures.add(failure);
            }
        }
        return List.copyOf(failures);
    }
}
