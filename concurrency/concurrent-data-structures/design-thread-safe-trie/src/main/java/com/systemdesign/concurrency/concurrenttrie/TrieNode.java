package com.systemdesign.concurrency.concurrenttrie;

import java.util.List;
import java.util.TreeMap;

final class TrieNode {
    final TreeMap<Character, TrieNode> children = new TreeMap<>();
    boolean terminal;

    void collect(StringBuilder path, List<String> result) {
        if (terminal) result.add(path.toString());
        children.forEach((letter, node) -> {
            path.append(letter);
            node.collect(path, result);
            path.setLength(path.length() - 1);
        });
    }
}
