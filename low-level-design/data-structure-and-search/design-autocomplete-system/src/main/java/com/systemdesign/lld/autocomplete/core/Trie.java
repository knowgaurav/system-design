package com.systemdesign.lld.autocomplete.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Prefix tree storing words along with their cumulative insertion frequencies.
 *
 * <p>Complexity (L = word/prefix length, M = nodes in the matched prefix subtree):
 * <ul>
 *   <li>{@link #insert(String)} — O(L) time, O(L) worst-case space</li>
 *   <li>{@link #searchPrefix(String)} — O(L) time</li>
 *   <li>{@link #collectSuggestions(TrieNode, String)} — O(M) time via DFS</li>
 * </ul>
 */
public class Trie {
    private final TrieNode root = new TrieNode();

    /**
     * Inserts {@code word} into the trie and increments its terminal frequency count.
     */
    public void insert(String word) {
        TrieNode currentNode = root;
        for (char character : word.toCharArray()) {
            currentNode = currentNode.getChildren().computeIfAbsent(character, key -> new TrieNode());
        }
        currentNode.setEndOfWord(true);
        currentNode.incrementFrequency();
    }

    /**
     * Walks the trie along {@code prefix} and returns the terminal node, or {@code null} if absent.
     * Passing {@code ""} returns the root node.
     */
    public TrieNode searchPrefix(String prefix) {
        TrieNode currentNode = root;
        for (char character : prefix.toCharArray()) {
            currentNode = currentNode.getChildren().get(character);
            if (currentNode == null) {
                return null;
            }
        }
        return currentNode;
    }

    /**
     * Collects every complete word stored in the subtree rooted at {@code startNode}.
     */
    public List<Suggestion> collectSuggestions(TrieNode startNode, String prefix) {
        List<Suggestion> suggestions = new ArrayList<>();
        collect(startNode, new StringBuilder(prefix), suggestions);
        return suggestions;
    }

    private void collect(TrieNode node, StringBuilder currentWord, List<Suggestion> suggestions) {
        if (node.isEndOfWord()) {
            suggestions.add(new Suggestion(currentWord.toString(), node.getFrequency()));
        }
        for (Map.Entry<Character, TrieNode> childEntry : node.getChildren().entrySet()) {
            currentWord.append(childEntry.getKey());
            collect(childEntry.getValue(), currentWord, suggestions);
            // Backtrack so the shared StringBuilder can be reused across sibling branches.
            currentWord.setLength(currentWord.length() - 1);
        }
    }
}
