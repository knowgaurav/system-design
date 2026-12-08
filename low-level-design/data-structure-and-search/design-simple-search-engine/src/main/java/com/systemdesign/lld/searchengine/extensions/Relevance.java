package com.systemdesign.lld.searchengine.extensions;

import com.systemdesign.lld.searchengine.strategies.scoring.ScoringStrategy;

public final class Relevance {
    private Relevance() {}

    public static final ScoringStrategy TF_IDF =
            t -> t.count() * (1 + Math.log((1.0 + t.documents()) / (1 + t.frequency())));
    public static final ScoringStrategy BM25 =
            t ->
                    Math.log1p((t.documents() - t.frequency() + 0.5) / (t.frequency() + 0.5))
                            * t.count()
                            * 2.2
                            / (t.count() + 1.2 * (0.25 + 0.75 * t.length() / t.average()));
}
