package com.systemdesign.lld.autocomplete.core;

import java.util.HashMap;
import java.util.Map;

/**
 * Single node in the prefix tree.
 * Uses a {@link HashMap} for children to support arbitrary characters (including spaces and Unicode)
 * without allocating a fixed-size alphabet array at every node.
 */
public class TrieNode {
    private final Map<Character, TrieNode> children = new HashMap<>();
    private boolean endOfWord;
    private int frequency;

    public Map<Character, TrieNode> getChildren() {
        return children;
    }

    public boolean isEndOfWord() {
        return endOfWord;
    }

    public void setEndOfWord(boolean endOfWord) {
        this.endOfWord = endOfWord;
    }

    public int getFrequency() {
        return frequency;
    }

    public void incrementFrequency() {
        frequency++;
    }
}
