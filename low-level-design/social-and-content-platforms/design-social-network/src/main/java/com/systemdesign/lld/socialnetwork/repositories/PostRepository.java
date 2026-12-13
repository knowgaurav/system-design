package com.systemdesign.lld.socialnetwork.repositories;

import com.systemdesign.lld.socialnetwork.entities.Comment;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class PostRepository {
    private final Map<Long, List<Comment>> comments = new HashMap<>();

    public synchronized void append(long id, Comment c) {
        comments.computeIfAbsent(id, k -> new ArrayList<>()).add(c);
    }

    public synchronized List<Comment> read(long id) {
        return List.copyOf(comments.getOrDefault(id, List.of()));
    }
}
