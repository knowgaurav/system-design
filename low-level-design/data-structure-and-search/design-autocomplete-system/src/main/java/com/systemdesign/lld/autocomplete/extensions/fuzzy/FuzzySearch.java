package com.systemdesign.lld.autocomplete.extensions.fuzzy;

import com.systemdesign.lld.autocomplete.core.Suggestion;
import com.systemdesign.lld.autocomplete.core.Trie;
import com.systemdesign.lld.autocomplete.core.TrieNode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Typo-tolerant search over a {@link Trie} using incremental Levenshtein edit distance.
 *
 * <p>As DFS descends one character at a time, it computes a single DP row against the query
 * instead of recomputing edit distance from scratch for every word, pruning entire subtrees
 * whose minimum row distance already exceeds {@code maxEdits}.
 */
public class FuzzySearch {
    private final Trie trie;

    public FuzzySearch(Trie trie) {
        this.trie = trie;
    }

    /**
     * Returns all indexed words within Levenshtein distance {@code <= maxEdits} of {@code query}.
     */
    public List<Suggestion> search(String query, int maxEdits) {
        String normalizedQuery = query.toLowerCase(Locale.ROOT);
        // Base DP row for the empty prefix "": edit distance to query[0..i) is i insertions.
        int[] initialDistances = new int[normalizedQuery.length() + 1];
        Arrays.setAll(initialDistances, position -> position);

        List<Suggestion> matches = new ArrayList<>();
        TrieNode root = trie.searchPrefix("");
        collectWithinBudget(root, new StringBuilder(), normalizedQuery, initialDistances, maxEdits, matches);
        return matches;
    }

    private void collectWithinBudget(TrieNode node, StringBuilder currentWord, String query,
                                     int[] distances, int maxEdits, List<Suggestion> matches) {
        if (node.isEndOfWord() && distances[query.length()] <= maxEdits) {
            matches.add(new Suggestion(currentWord.toString(), node.getFrequency()));
        }
        // Distances never shrink below the smallest value in the row, so a row over budget ends this branch.
        if (Arrays.stream(distances).min().orElseThrow() > maxEdits) {
            return;
        }
        for (Map.Entry<Character, TrieNode> childEntry : node.getChildren().entrySet()) {
            char character = childEntry.getKey();
            currentWord.append(character);
            collectWithinBudget(childEntry.getValue(), currentWord, query,
                    nextDistances(distances, query, character), maxEdits, matches);
            currentWord.setLength(currentWord.length() - 1);
        }
    }

    /**
     * Computes the next Levenshtein DP row after appending {@code character} to the trie path.
     */
    private static int[] nextDistances(int[] previousDistances, String query, char character) {
        int[] currentDistances = new int[previousDistances.length];
        currentDistances[0] = previousDistances[0] + 1;
        for (int position = 1; position < currentDistances.length; position++) {
            int substitutionCost = query.charAt(position - 1) == character ? 0 : 1;
            int substitution = previousDistances[position - 1] + substitutionCost;
            int insertion = previousDistances[position] + 1;
            int deletion = currentDistances[position - 1] + 1;
            currentDistances[position] = Math.min(substitution, Math.min(insertion, deletion));
        }
        return currentDistances;
    }
}
