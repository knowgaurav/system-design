package com.systemdesign.lld.searchengine;

import com.systemdesign.lld.searchengine.strategies.scoring.ScoringStrategy;
import com.systemdesign.lld.searchengine.strategies.scoring.TermFrequencyScoringStrategy;
import com.systemdesign.lld.searchengine.strategies.scoring.TitleBoostScoringStrategy;

public final class SearchEngineDemo {
    public static void main(String[] args) throws Exception {
        var engine = new SearchEngine();
        engine.index("a", "Cold brew", "coffee and ice");
        engine.index("b", "Tea", "cold morning brew");
        System.out.println(engine.page("\"cold brew\" OR tea", ScoringStrategy.BM25, 0, 2));
        System.out.println(
                engine.page("cold AND brew", ScoringStrategy.TF_IDF.boostTitle(2), 0, 1));

        System.out.println(
                engine.page(
                        "brew",
                        new TitleBoostScoringStrategy(new TermFrequencyScoringStrategy(), 2),
                        0,
                        2));
    }
}
