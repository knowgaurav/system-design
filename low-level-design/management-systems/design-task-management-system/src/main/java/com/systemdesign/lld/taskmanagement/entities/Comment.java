package com.systemdesign.lld.taskmanagement.entities;

public record Comment(String author, String text) {
    public Comment {
        if (author.isBlank() || text.isBlank()) {
            throw new IllegalArgumentException();
        }
    }
}
