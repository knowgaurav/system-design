package com.systemdesign.lld.searchengine;

class TermFrequencyScoringStrategy implements ScoringStrategy {
    @Override
    public double calculateScore(String term, Posting posting, Document document) {

        return posting.getFrequency();
    }
}
