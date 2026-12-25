package com.systemdesign.lld.autocomplete.extensions.recency;

import com.systemdesign.lld.autocomplete.AutocompleteSystem;
import com.systemdesign.lld.autocomplete.builder.AutocompleteSystemBuilder;
import com.systemdesign.lld.autocomplete.strategy.FrequencyBasedRanking;
import com.systemdesign.lld.autocomplete.strategy.RankingStrategy;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Compares raw {@link FrequencyBasedRanking} against {@link RecencyWeightedRanking}
 * when an older query has 10x more total hits than a recent query.
 */
public class RecencyWeightedRankingDemo {
    public static void main(String[] args) {
        Clock clock = Clock.systemUTC();
        Instant currentTime = clock.instant();
        Map<String, Instant> lastSearchedTimes = Map.of(
                "world cup", currentTime.minus(Duration.ofDays(365)),
                "world map", currentTime.minus(Duration.ofDays(1)));

        System.out.println("=== Recency-weighted ranking, 30-day half-life ===");
        printSuggestions("Frequency", new FrequencyBasedRanking());
        printSuggestions("Recency", new RecencyWeightedRanking(lastSearchedTimes, Duration.ofDays(30), clock));
    }

    private static void printSuggestions(String rankingName, RankingStrategy rankingStrategy) {
        AutocompleteSystem system = new AutocompleteSystemBuilder()
                .withRankingStrategy(rankingStrategy)
                .build();
        system.addWords(Collections.nCopies(100, "world cup"));
        system.addWords(Collections.nCopies(10, "world map"));
        List<String> suggestions = system.getSuggestions("world");
        System.out.printf("%-9s world -> %s%n", rankingName, suggestions);
    }
}
