package com.systemdesign.lld.socialnetwork.services;

import com.systemdesign.lld.socialnetwork.entities.Post;

import java.util.Comparator;
import java.util.List;

public final class NewsFeedService {
    public List<Post> rank(List<Post> posts, Comparator<Post> order, int limit) {
        return posts.stream().sorted(order).limit(limit).toList();
    }
}
