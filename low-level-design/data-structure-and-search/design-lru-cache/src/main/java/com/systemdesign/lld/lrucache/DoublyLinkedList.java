package com.systemdesign.lld.lrucache;

/**
 * Sentinel-bounded doubly linked list providing O(1) recency ordering.
 *
 * <p>{@code head.next} is the Most Recently Used (MRU) node;
 * {@code tail.prev} is the Least Recently Used (LRU) node.
 */
final class DoublyLinkedList<K, V> {

    private final Node<K, V> head;
    private final Node<K, V> tail;

    DoublyLinkedList() {
        this.head = new Node<>(null, null);
        this.tail = new Node<>(null, null);
        this.head.next = this.tail;
        this.tail.prev = this.head;
    }

    void addToFront(Node<K, V> node) {
        Node<K, V> first = head.next;
        node.prev = head;
        node.next = first;
        head.next = node;
        first.prev = node;
    }

    void remove(Node<K, V> node) {
        node.prev.next = node.next;
        node.next.prev = node.prev;
        node.prev = null;
        node.next = null;
    }

    void moveToFront(Node<K, V> node) {
        if (head.next == node) {
            return;
        }
        remove(node);
        addToFront(node);
    }

    Node<K, V> removeLast() {
        if (head.next == tail) {
            return null;
        }
        Node<K, V> lru = tail.prev;
        remove(lru);
        return lru;
    }

    void clear() {
        head.next = tail;
        tail.prev = head;
    }
}
