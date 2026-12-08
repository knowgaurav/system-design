package com.systemdesign.lld.searchengine;

import java.util.List;

interface RankingStrategy {
    void rank(List<SearchResult> results);
}
