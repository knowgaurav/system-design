package com.systemdesign.lld.searchengine.strategies.ranking;

import com.systemdesign.lld.searchengine.entities.SearchResult;

public final class ScoreBasedRankingStrategy implements RankingStrategy {
    public int compare(SearchResult a, SearchResult b) {
        return Double.compare(b.score(), a.score());
    }
}
