package com.systemdesign.lld.stackoverflow.entities;

import java.util.Map;

public final class Post implements Content {
    public final String author, text;
    public final Map<String, Integer> votes;

    public Post(String author, String text, Map<String, Integer> votes) {
        this.author = author;
        this.text = text;
        this.votes = votes;
    }

    public String author() {
        return author;
    }

    public int score() {
        return votes.values().stream().mapToInt(Integer::intValue).sum();
    }
}
