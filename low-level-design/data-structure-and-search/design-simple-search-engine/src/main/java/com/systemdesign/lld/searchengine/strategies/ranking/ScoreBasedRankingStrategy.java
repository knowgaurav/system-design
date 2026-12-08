package com.systemdesign.lld.searchengine;

import java.util.Comparator;
import java.util.List;

class ScoreBasedRankingStrategy implements RankingStrategy {
    @Override
    public void rank(List<SearchResult> results) {

        results.sort(Comparator.comparing(SearchResult::getScore).reversed());
    }
}
