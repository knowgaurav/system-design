package com.systemdesign.lld.searchengine;

interface ScoringStrategy {
    double calculateScore(String term, Posting posting, Document document);
}
