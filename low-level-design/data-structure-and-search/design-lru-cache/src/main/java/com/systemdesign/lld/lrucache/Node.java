package com.systemdesign.lld.lrucache;

/**
 * Doubly linked list node storing a cache entry's key, value, and neighbor pointers.
 */
final class Node<K, V> {

    final K key;
    V value;
    Node<K, V> prev;
    Node<K, V> next;

    Node(K key, V value) {
        this.key = key;
        this.value = value;
    }
}
