package com.systemdesign.lld.autocomplete.builder;

import com.systemdesign.lld.autocomplete.AutocompleteSystem;
import com.systemdesign.lld.autocomplete.strategy.FrequencyBasedRanking;
import com.systemdesign.lld.autocomplete.strategy.RankingStrategy;
import java.util.Objects;

/**
 * Fluent builder for {@link AutocompleteSystem} with sensible defaults
 * ({@link FrequencyBasedRanking} and a top-10 suggestion limit).
 */
public class AutocompleteSystemBuilder {
    private static final int DEFAULT_MAX_SUGGESTIONS = 10;

    private RankingStrategy rankingStrategy = new FrequencyBasedRanking();
    private int maxSuggestions = DEFAULT_MAX_SUGGESTIONS;

    public AutocompleteSystemBuilder withRankingStrategy(RankingStrategy rankingStrategy) {
        this.rankingStrategy = Objects.requireNonNull(rankingStrategy, "rankingStrategy must not be null");
        return this;
    }

    public AutocompleteSystemBuilder withMaxSuggestions(int maxSuggestions) {
        if (maxSuggestions < 1) {
            throw new IllegalArgumentException("maxSuggestions must be at least 1");
        }
        this.maxSuggestions = maxSuggestions;
        return this;
    }

    public AutocompleteSystem build() {
        return new AutocompleteSystem(rankingStrategy, maxSuggestions);
    }
}
