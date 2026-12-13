package com.systemdesign.lld.stackoverflow.entities;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public final class Question implements Content {
    public final String author;
    public String title;
    public long accepted;
    public final Map<Long, Post> answers = new HashMap<>();
    public final Set<String> tags;

    public Question(String author, String title, Set<String> tags) {
        this.author = author;
        this.title = title;
        this.tags = Set.copyOf(tags);
    }

    public String author() {
        return author;
    }
}
