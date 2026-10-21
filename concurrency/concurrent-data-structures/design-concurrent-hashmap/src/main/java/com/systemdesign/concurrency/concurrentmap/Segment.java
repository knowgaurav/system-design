package com.systemdesign.concurrency.concurrentmap;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Function;

final class Segment<K, V> {
    private final Map<K, V> table = new HashMap<>();
    private final ReentrantReadWriteLock guard = new ReentrantReadWriteLock();

    <R> R read(Function<Map<K, V>, R> action) {
        return access(guard.readLock(), action);
    }

    <R> R write(Function<Map<K, V>, R> action) {
        return access(guard.writeLock(), action);
    }

    private <R> R access(Lock lock, Function<Map<K, V>, R> action) {
        lock.lock();
        try {
            return action.apply(table);
        } finally {
            lock.unlock();
        }
    }
}
