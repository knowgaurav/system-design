package com.systemdesign.concurrency.concurrenttrie;

import java.util.List;

import static com.systemdesign.concurrency.concurrenttrie.ConcurrentTrieDemo.race;

public final class ConcurrentTrieTest {

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Invariant failed");
    }

    public static void main(String[] args) throws Exception {
        sharedPrefixes();
        pruneAndSnapshot();
        System.out.println("Passed 2 checks for ConcurrentTrie");
    }

    private static void sharedPrefixes() throws Exception {
        var trie = new ConcurrentTrie();
        race(100, i -> () -> trie.insert("a" + (i % 50)));
        check(trie.size() == 50 && trie.startsWith("a") && !trie.search("a"));
        race(50, i -> () -> {
            if (i % 2 == 0) check(trie.delete("a" + i));
            else check(trie.search("a" + i));
        });
        check(trie.getWordsWithPrefix("a").size() == 25);
    }

    private static void pruneAndSnapshot() throws Exception {
        var trie = new ConcurrentTrie();
        trie.insert("car");
        trie.insert("cart");
        var before = trie.getWordsWithPrefix("ca");
        check(trie.delete("car") && !trie.search("car") && trie.search("cart"));
        check(before.equals(List.of("car", "cart")));
        check(trie.delete("cart") && !trie.startsWith("ca"));
    }
}
