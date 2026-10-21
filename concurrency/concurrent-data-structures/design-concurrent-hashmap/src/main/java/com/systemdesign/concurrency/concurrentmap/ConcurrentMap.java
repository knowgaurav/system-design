package com.systemdesign.concurrency.concurrentmap;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

public final class ConcurrentMap<K, V> implements Iterable<Map.Entry<K, V>> {
    private final List<Segment<K, V>> segments = new ArrayList<>();

    public ConcurrentMap(int stripes) {
        if (stripes < 1) throw new IllegalArgumentException();
        for (int i = 0; i < stripes; i++) segments.add(new Segment<>());
    }

    private Segment<K, V> stripe(K key) {
        return segments.get(Math.floorMod(key.hashCode(), segments.size()));
    }

    public V get(K key) {
        return stripe(key).read(m -> m.get(key));
    }

    public V put(K key, V value) {
        return stripe(key).write(m -> m.put(key, Objects.requireNonNull(value)));
    }

    public V remove(K key) {
        return stripe(key).write(m -> m.remove(key));
    }

    public V putIfAbsent(K key, V value) {
        return stripe(key).write(m -> m.putIfAbsent(key, Objects.requireNonNull(value)));
    }

    public V computeIfAbsent(K key, Function<K, V> factory) {
        return stripe(key).write(m -> m.computeIfAbsent(key, factory));
    }

    public int size() {
        int count = 0;
        for (var segment : segments) count += segment.read(Map::size);
        return count;
    }

    @Override
    public Iterator<Map.Entry<K, V>> iterator() {
        var result = new ArrayList<Map.Entry<K, V>>();
        for (var segment : segments) {
            result.addAll(segment.read(m -> Map.copyOf(m).entrySet()));
        }
        return result.iterator();
    }
}
