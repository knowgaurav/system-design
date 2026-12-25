package com.systemdesign.lld.autocomplete;

import com.systemdesign.lld.autocomplete.builder.AutocompleteSystemBuilder;
import com.systemdesign.lld.autocomplete.strategy.AlphabeticalRanking;
import com.systemdesign.lld.autocomplete.strategy.FrequencyBasedRanking;
import java.util.List;

/**
 * Runnable walkthrough showcasing frequency-based ranking, alphabetical ranking,
 * case-insensitive lookups, and runtime insertions.
 */
public class AutocompleteDemo {
    private static final List<String> SEARCH_HISTORY = List.of(
            "canada", "canada", "Canada", "CANADA",
            "car", "car", "car",
            "candy", "candy",
            "cat", "cart", "cartoon",
            "dog", "door");

    public static void main(String[] args) {
        AutocompleteSystem frequencySystem = new AutocompleteSystemBuilder()
                .withRankingStrategy(new FrequencyBasedRanking())
                .withMaxSuggestions(5)
                .build();
        frequencySystem.addWords(SEARCH_HISTORY);

        System.out.println("=== Frequency-based ranking, top 5 ===");
        printSuggestions(frequencySystem, "ca");
        printSuggestions(frequencySystem, "CAR");
        printSuggestions(frequencySystem, "xyz");

        AutocompleteSystem alphabeticalSystem = new AutocompleteSystemBuilder()
                .withRankingStrategy(new AlphabeticalRanking())
                .withMaxSuggestions(3)
                .build();
        alphabeticalSystem.addWords(SEARCH_HISTORY);

        System.out.println("=== Alphabetical ranking, top 3 ===");
        printSuggestions(alphabeticalSystem, "ca");
        printSuggestions(alphabeticalSystem, "do");

        System.out.println("=== Adding words at runtime ===");
        alphabeticalSystem.addWord("cab");
        printSuggestions(alphabeticalSystem, "ca");
    }

    private static void printSuggestions(AutocompleteSystem system, String prefix) {
        System.out.printf("%-5s -> %s%n", prefix, system.getSuggestions(prefix));
    }
}
