package com.systemdesign.lld.linkedin.strategy;

import com.systemdesign.lld.linkedin.models.Post;

public final class ChronologicalSortStrategy implements FeedSortingStrategy {
    public int compare(Post a, Post b) {
        return Long.compare(b.id(), a.id());
    }
}
