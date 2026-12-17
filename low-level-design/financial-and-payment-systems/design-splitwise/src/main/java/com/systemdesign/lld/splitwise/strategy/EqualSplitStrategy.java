package com.systemdesign.lld.splitwise.strategy;

import com.systemdesign.lld.splitwise.exceptions.InvalidSplitException;

import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

public final class EqualSplitStrategy implements SplitStrategy {
    public Map<String, Long> shares(long total, Map<String, Long> weights) {
        if (weights.isEmpty()) {
            throw new InvalidSplitException("Missing members");
        }
        var result = new TreeMap<String, Long>();
        long spare = total % weights.size();
        for (String id : new TreeSet<>(weights.keySet())) {
            result.put(id, total / weights.size() + (spare-- > 0 ? 1 : 0));
        }
        return result;
    }
}
