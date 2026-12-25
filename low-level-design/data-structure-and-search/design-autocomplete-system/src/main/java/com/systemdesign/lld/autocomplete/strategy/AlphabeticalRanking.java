package com.systemdesign.lld.autocomplete.strategy;

import com.systemdesign.lld.autocomplete.core.Suggestion;
import java.util.Comparator;
import java.util.List;

/**
 * Ranks suggestions in ascending lexicographical (A-Z) order, ignoring frequency weight.
 */
public class AlphabeticalRanking implements RankingStrategy {

    @Override
    public List<Suggestion> rank(List<Suggestion> suggestions) {
        return suggestions.stream()
                .sorted(Comparator.comparing(Suggestion::getWord))
                .toList();
    }
}
