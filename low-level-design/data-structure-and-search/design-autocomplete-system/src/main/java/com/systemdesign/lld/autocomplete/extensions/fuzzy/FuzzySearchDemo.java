package com.systemdesign.lld.autocomplete.extensions.fuzzy;

import com.systemdesign.lld.autocomplete.core.Suggestion;
import com.systemdesign.lld.autocomplete.core.Trie;
import com.systemdesign.lld.autocomplete.strategy.FrequencyBasedRanking;
import java.util.List;

/**
 * Demonstrates typo-tolerant lookup via {@link FuzzySearch} with edit budgets of 1 and 2.
 */
public class FuzzySearchDemo {
    public static void main(String[] args) {
        Trie trie = new Trie();
        List.of("receive", "receive", "receiver", "recipe", "relieve", "banana").forEach(trie::insert);
        FuzzySearch fuzzySearch = new FuzzySearch(trie);

        System.out.println("=== Fuzzy search ===");
        System.out.println("Exact prefix 'recieve' found: " + (trie.searchPrefix("recieve") != null));
        printMatches(fuzzySearch, "recieve", 1);
        printMatches(fuzzySearch, "recieve", 2);
        printMatches(fuzzySearch, "bananna", 1);
    }

    private static void printMatches(FuzzySearch fuzzySearch, String query, int maxEdits) {
        List<String> words = new FrequencyBasedRanking().rank(fuzzySearch.search(query, maxEdits)).stream()
                .map(Suggestion::getWord)
                .toList();
        System.out.printf("%s (max edits %d) -> %s%n", query, maxEdits, words);
    }
}
