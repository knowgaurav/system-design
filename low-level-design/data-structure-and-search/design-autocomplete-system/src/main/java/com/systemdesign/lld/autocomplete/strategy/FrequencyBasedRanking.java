package com.systemdesign.lld.autocomplete.strategy;

import com.systemdesign.lld.autocomplete.core.Suggestion;
import java.util.Comparator;
import java.util.List;

/**
 * Ranks suggestions by highest search frequency first, breaking ties alphabetically.
 */
public class FrequencyBasedRanking implements RankingStrategy {
    private static final Comparator<Suggestion> HIGHEST_FREQUENCY_FIRST =
            Comparator.comparingInt(Suggestion::getWeight)
                    .reversed()
                    .thenComparing(Suggestion::getWord);

    @Override
    public List<Suggestion> rank(List<Suggestion> suggestions) {
        return suggestions.stream()
                .sorted(HIGHEST_FREQUENCY_FIRST)
                .toList();
    }
}
