package com.systemdesign.lld.socialnetwork.strategy;

import com.systemdesign.lld.socialnetwork.entities.Post;

public final class ChronologicalStrategy implements NewsFeedGenerationStrategy {
    public int compare(Post a, Post b) {
        return Long.compare(b.id(), a.id());
    }
}
