package com.systemdesign.concurrency.concurrenttrie;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Function;

public final class ConcurrentTrie {
    private final TrieNode root = new TrieNode();
    private final ReentrantReadWriteLock gate = new ReentrantReadWriteLock(true);
    private int size;

    public boolean insert(String word) {
        gate.writeLock().lock();
        try {
            var node = root;
            for (int i = 0; i < word.length(); i++) {
                node = node.children.computeIfAbsent(word.charAt(i), c -> new TrieNode());
            }
            if (node.terminal) return false;
            node.terminal = true;
            size++;
            return true;
        } finally {
            gate.writeLock().unlock();
        }
    }

    public boolean delete(String word) {
        gate.writeLock().lock();
        try {
            var path = new ArrayList<TrieNode>();
            path.add(root);
            for (int i = 0; i < word.length(); i++) {
                var next = path.getLast().children.get(word.charAt(i));
                if (next == null) return false;
                path.add(next);
            }
            if (!path.getLast().terminal) return false;
            path.getLast().terminal = false;
            size--;
            for (int i = word.length(); i > 0; i--) {
                var child = path.get(i);
                if (child.terminal || !child.children.isEmpty()) break;
                path.get(i - 1).children.remove(word.charAt(i - 1));
            }
            return true;
        } finally {
            gate.writeLock().unlock();
        }
    }

    private <R> R read(String prefix, Function<TrieNode, R> query) {
        gate.readLock().lock();
        try {
            var node = root;
            for (int i = 0; i < prefix.length() && node != null; i++) {
                node = node.children.get(prefix.charAt(i));
            }
            return query.apply(node);
        } finally {
            gate.readLock().unlock();
        }
    }

    public boolean search(String word) {
        return read(word, n -> n != null && n.terminal);
    }

    public boolean startsWith(String prefix) {
        return read(prefix, n -> n != null && size > 0);
    }

    public int size() {
        return read("", n -> size);
    }

    public List<String> getWordsWithPrefix(String prefix) {
        return read(prefix, n -> {
            var result = new ArrayList<String>();
            if (n != null) n.collect(new StringBuilder(prefix), result);
            return List.copyOf(result);
        });
    }
}
