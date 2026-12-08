package com.systemdesign.lld.searchengine.strategies.scoring;

public final class TermFrequencyScoringStrategy implements ScoringStrategy {
    public double score(Stats term) {
        return term.count();
    }
}
