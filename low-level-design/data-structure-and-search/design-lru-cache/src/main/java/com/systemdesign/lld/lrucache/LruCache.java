package com.systemdesign.lld.lrucache;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Thread-safe O(1) Least Recently Used (LRU) Cache coordinating
 * a {@link HashMap} for key lookup and a {@link DoublyLinkedList} for recency
 * order.
 */
public class LruCache<K, V> {

    private final int capacity;
    private final Map<K, Node<K, V>> map;
    private final DoublyLinkedList<K, V> order;
    private final Object lock = new Object();

    public LruCache(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be positive, got: " + capacity);
        }
        this.capacity = capacity;
        this.map = new HashMap<>(Math.min(capacity, 1024));
        this.order = new DoublyLinkedList<>();
    }

    /**
     * Returns the value for {@code key} and promotes it to MRU, or {@code null} on
     * a miss.
     */
    public V get(K key) {
        Objects.requireNonNull(key, "key must not be null");
        synchronized (lock) {
            Node<K, V> node = map.get(key);
            if (node == null) {
                return null;
            }
            order.moveToFront(node);
            return node.value;
        }
    }

    /**
     * Inserts or updates {@code key -> value} as MRU. Evicts the LRU entry if at
     * capacity.
     */
    public void put(K key, V value) {
        Objects.requireNonNull(key, "key must not be null");
        Objects.requireNonNull(value, "value must not be null");
        synchronized (lock) {
            Node<K, V> existing = map.get(key);
            if (existing != null) {
                existing.value = value;
                order.moveToFront(existing);
                return;
            }

            if (map.size() == capacity) {
                Node<K, V> evicted = order.removeLast();
                if (evicted != null) {
                    map.remove(evicted.key);
                }
            }

            Node<K, V> node = new Node<>(key, value);
            order.addToFront(node);
            map.put(key, node);
        }
    }

    /**
     * Removes {@code key} from the cache and returns its previous value, or
     * {@code null} if absent.
     */
    public V remove(K key) {
        Objects.requireNonNull(key, "key must not be null");
        synchronized (lock) {
            Node<K, V> node = map.remove(key);
            if (node == null) {
                return null;
            }
            order.remove(node);
            return node.value;
        }
    }

    public int size() {
        synchronized (lock) {
            return map.size();
        }
    }

    public int capacity() {
        return capacity;
    }

    public void clear() {
        synchronized (lock) {
            map.clear();
            order.clear();
        }
    }
}
