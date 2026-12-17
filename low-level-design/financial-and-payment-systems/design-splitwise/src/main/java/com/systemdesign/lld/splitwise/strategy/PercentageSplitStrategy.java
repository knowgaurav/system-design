package com.systemdesign.lld.splitwise.strategy;

import java.util.Map;
import java.util.TreeMap;

public final class PercentageSplitStrategy implements SplitStrategy {
    public Map<String, Long> shares(long total, Map<String, Long> weights) {
        new ExactSplitStrategy().shares(100, weights);
        Map<String, Long> result = new TreeMap<>();
        long left = total;
        for (var w : weights.entrySet()) {
            long value = total / 100 * w.getValue() + total % 100 * w.getValue() / 100;
            result.put(w.getKey(), value);
            left -= value;
        }
        for (String id : result.keySet()) {
            if (left > 0 && weights.get(id) > 0) {
                result.merge(id, 1L, Long::sum);
                left--;
            }
        }
        return result;
    }
}
