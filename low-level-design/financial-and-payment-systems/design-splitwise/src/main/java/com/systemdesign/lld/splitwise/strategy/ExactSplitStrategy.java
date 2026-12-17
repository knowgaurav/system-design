package com.systemdesign.lld.splitwise.strategy;

import com.systemdesign.lld.splitwise.exceptions.InvalidSplitException;

import java.util.Map;

public final class ExactSplitStrategy implements SplitStrategy {
    public Map<String, Long> shares(long total, Map<String, Long> weights) {
        if (weights.values().stream().anyMatch(n -> n < 0)
                || weights.values().stream().reduce(0L, Math::addExact) != total) {
            throw new InvalidSplitException("Mismatched amount");
        }
        return Map.copyOf(weights);
    }
}
