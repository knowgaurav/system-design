package com.systemdesign.lld.linkedin.models;

import java.util.List;

public record NewsFeed(List<Post> posts) {
    public NewsFeed {
        posts = List.copyOf(posts);
    }
}
