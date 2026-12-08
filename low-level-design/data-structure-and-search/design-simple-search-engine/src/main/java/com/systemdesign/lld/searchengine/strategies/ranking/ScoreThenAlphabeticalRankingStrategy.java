package com.systemdesign.lld.searchengine.strategies.ranking;

import com.systemdesign.lld.searchengine.entities.SearchResult;

public final class ScoreThenAlphabeticalRankingStrategy implements RankingStrategy {
    public int compare(SearchResult a, SearchResult b) {
        int score = Double.compare(b.score(), a.score());
        return score != 0 ? score : a.title().compareTo(b.title());
    }
}
