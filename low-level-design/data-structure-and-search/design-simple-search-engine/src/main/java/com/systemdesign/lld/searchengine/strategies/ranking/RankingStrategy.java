package com.systemdesign.lld.searchengine.strategies.ranking;

import com.systemdesign.lld.searchengine.entities.SearchResult;

import java.util.Comparator;

public interface RankingStrategy extends Comparator<SearchResult> {}
