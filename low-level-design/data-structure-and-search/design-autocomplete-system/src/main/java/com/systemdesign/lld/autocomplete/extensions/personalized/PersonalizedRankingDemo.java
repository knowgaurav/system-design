package com.systemdesign.lld.autocomplete.extensions.personalized;

import com.systemdesign.lld.autocomplete.core.Suggestion;
import com.systemdesign.lld.autocomplete.core.Trie;
import com.systemdesign.lld.autocomplete.strategy.FrequencyBasedRanking;
import com.systemdesign.lld.autocomplete.strategy.RankingStrategy;
import java.util.List;
import java.util.Map;

/**
 * Demonstrates per-user ranking over one shared {@link Trie} using {@link PersonalizedRanking}.
 */
public class PersonalizedRankingDemo {
    public static void main(String[] args) {
        Trie sharedTrie = new Trie();
        List.of("kubernetes", "kung fu", "kung fu", "kung fu", "kurta", "kurta").forEach(sharedTrie::insert);

        System.out.println("=== Personalized ranking on one shared trie ===");
        printSuggestions("Everyone", sharedTrie, new FrequencyBasedRanking());
        printSuggestions("Developer", sharedTrie, new PersonalizedRanking(Map.of("kubernetes", 10)));
        printSuggestions("Shopper", sharedTrie, new PersonalizedRanking(Map.of("kurta", 5)));
    }

    private static void printSuggestions(String userName, Trie trie, RankingStrategy rankingStrategy) {
        List<Suggestion> matches = trie.collectSuggestions(trie.searchPrefix("ku"), "ku");
        List<String> words = rankingStrategy.rank(matches).stream()
                .map(Suggestion::getWord)
                .toList();
        System.out.printf("%-9s ku -> %s%n", userName, words);
    }
}
