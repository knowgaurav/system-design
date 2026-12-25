package com.systemdesign.lld.autocomplete.concurrency;

import com.systemdesign.lld.autocomplete.core.Suggestion;
import com.systemdesign.lld.autocomplete.core.Trie;
import com.systemdesign.lld.autocomplete.core.TrieNode;
import java.util.List;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Thread-safe wrapper around {@link Trie} using a {@link ReentrantReadWriteLock}.
 *
 * <p>Because autocomplete workloads are heavily read-biased, a read-write lock allows
 * multiple prefix queries to traverse the trie concurrently while serializing writes.
 */
public class ConcurrentTrie {
    private final Trie trie = new Trie();
    private final ReadWriteLock readWriteLock = new ReentrantReadWriteLock();

    /**
     * Acquires the exclusive write lock to insert {@code word} and increment its frequency.
     */
    public void insert(String word) {
        readWriteLock.writeLock().lock();
        try {
            trie.insert(word);
        } finally {
            readWriteLock.writeLock().unlock();
        }
    }

    /**
     * Atomically locates {@code prefix} and collects all matching words under a shared read lock.
     */
    public List<Suggestion> suggestionsFor(String prefix) {
        // One read lock covers both the prefix lookup and the subtree walk, so no insert can run between them.
        readWriteLock.readLock().lock();
        try {
            TrieNode prefixNode = trie.searchPrefix(prefix);
            return prefixNode == null ? List.of() : trie.collectSuggestions(prefixNode, prefix);
        } finally {
            readWriteLock.readLock().unlock();
        }
    }
}
