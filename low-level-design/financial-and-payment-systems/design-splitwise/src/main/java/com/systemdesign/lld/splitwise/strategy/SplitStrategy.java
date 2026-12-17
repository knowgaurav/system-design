package com.systemdesign.lld.splitwise.strategy;

import java.util.Map;

@FunctionalInterface
public interface SplitStrategy {
    Map<String, Long> shares(long total, Map<String, Long> weights);
}
