package com.systemdesign.lld.searchengine.strategies.scoring;

import com.systemdesign.lld.searchengine.extensions.Relevance;

@FunctionalInterface
public interface ScoringStrategy {
    record Stats(
            int count, int frequency, int documents, int length, double average, boolean title) {}

    double score(Stats term);

    ScoringStrategy FREQUENCY = t -> t.count;
    ScoringStrategy TF_IDF = t -> Relevance.TF_IDF.score(t);
    ScoringStrategy BM25 = t -> Relevance.BM25.score(t);

    default ScoringStrategy boostTitle(double multiplier) {
        if (!Double.isFinite(multiplier) || multiplier < 1) {
            throw new IllegalArgumentException("Invalid boost");
        }
        return t -> score(t) * (t.title ? multiplier : 1);
    }
}
