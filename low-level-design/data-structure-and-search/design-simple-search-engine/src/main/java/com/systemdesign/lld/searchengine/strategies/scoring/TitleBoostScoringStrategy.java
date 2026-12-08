package com.systemdesign.lld.searchengine.strategies.scoring;

public record TitleBoostScoringStrategy(ScoringStrategy base, double factor)
        implements ScoringStrategy {
    public double score(Stats term) {
        return base.boostTitle(factor).score(term);
    }
}
