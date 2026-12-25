package com.systemdesign.lld.autocomplete.extensions.recency;

import com.systemdesign.lld.autocomplete.core.Suggestion;
import com.systemdesign.lld.autocomplete.strategy.RankingStrategy;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * {@link RankingStrategy} applying exponential time decay to frequency weights so stale
 * historical queries lose priority to recently trending terms.
 *
 * <p>Score formula: {@code weight * 0.5 ^ (elapsed / halfLife)}.
 * Injecting {@link Clock} keeps time-dependent scoring deterministic in tests.
 */
public class RecencyWeightedRanking implements RankingStrategy {
    private final Map<String, Instant> lastSearchedTimes;
    private final Duration halfLife;
    private final Clock clock;

    public RecencyWeightedRanking(Map<String, Instant> lastSearchedTimes, Duration halfLife, Clock clock) {
        if (halfLife.isZero() || halfLife.isNegative()) {
            throw new IllegalArgumentException("halfLife must be positive");
        }
        this.lastSearchedTimes = Map.copyOf(lastSearchedTimes);
        this.halfLife = halfLife;
        this.clock = clock;
    }

    @Override
    public List<Suggestion> rank(List<Suggestion> suggestions) {
        // Capture one reference instant so every candidate is decayed against the exact same timestamp.
        Instant currentTime = clock.instant();
        return suggestions.stream()
                .sorted(Comparator.comparingDouble(
                                (Suggestion suggestion) -> decayedScore(suggestion, currentTime))
                        .reversed()
                        .thenComparing(Suggestion::getWord))
                .toList();
    }

    private double decayedScore(Suggestion suggestion, Instant currentTime) {
        Instant lastSearchedTime = lastSearchedTimes.getOrDefault(suggestion.getWord(), currentTime);
        double elapsedHalfLives =
                (double) Duration.between(lastSearchedTime, currentTime).toMillis() / halfLife.toMillis();
        return suggestion.getWeight() * Math.pow(0.5, elapsedHalfLives);
    }
}
