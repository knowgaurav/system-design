package com.systemdesign.lld.autocomplete.extensions.personalized;

import com.systemdesign.lld.autocomplete.core.Suggestion;
import com.systemdesign.lld.autocomplete.core.Trie;
import com.systemdesign.lld.autocomplete.strategy.RankingStrategy;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * {@link RankingStrategy} that boosts global suggestion weights with a user's personal search history.
 * Allows multiple users to share a single global {@link Trie} while seeing tailored rankings.
 */
public class PersonalizedRanking implements RankingStrategy {
    private final Map<String, Integer> userSearchCounts;

    public PersonalizedRanking(Map<String, Integer> userSearchCounts) {
        // Defensive copy keeps ranking behavior immutable even if the caller mutates their map.
        this.userSearchCounts = Map.copyOf(userSearchCounts);
    }

    @Override
    public List<Suggestion> rank(List<Suggestion> suggestions) {
        return suggestions.stream()
                .sorted(Comparator.comparingInt(this::personalScore)
                        .reversed()
                        .thenComparing(Suggestion::getWord))
                .toList();
    }

    private int personalScore(Suggestion suggestion) {
        return suggestion.getWeight() + userSearchCounts.getOrDefault(suggestion.getWord(), 0);
    }
}
