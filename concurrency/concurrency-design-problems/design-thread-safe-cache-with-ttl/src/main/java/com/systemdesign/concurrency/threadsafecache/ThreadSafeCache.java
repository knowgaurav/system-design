package com.systemdesign.concurrency.threadsafecache;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

public final class ThreadSafeCache<K, V> implements AutoCloseable {
    private final ConcurrentHashMap<K, CacheEntry<V>> entries = new ConcurrentHashMap<>();
    private final ScheduledThreadPoolExecutor cleaner = new ScheduledThreadPoolExecutor(1);
    private final LongSupplier clock;

    public ThreadSafeCache() {
        this(System::nanoTime);
    }

    public ThreadSafeCache(LongSupplier clock) {
        this.clock = Objects.requireNonNull(clock);
        cleaner.scheduleWithFixedDelay(this::sweep, 1, 1, TimeUnit.MINUTES);
    }

    public void put(K key, V value, Duration ttl) {
        Objects.requireNonNull(value);
        long nanos = ttl.toNanos();
        if (nanos <= 0) throw new IllegalArgumentException("positive TTL required");
        entries.compute(key, (k, old) -> new CacheEntry<>(value, clock.getAsLong() + nanos));
    }

    public V get(K key) {
        var entry = entries.computeIfPresent(key, (k, e) -> e.liveAt(clock.getAsLong()) ? e : null);
        return entry == null ? null : entry.value();
    }

    public void sweep() {
        entries.forEach((k, e) -> {
            if (!e.liveAt(clock.getAsLong())) entries.remove(k, e);
        });
    }

    public int size() {
        sweep();
        return entries.size();
    }

    @Override
    public void close() {
        cleaner.shutdownNow();
    }
}
