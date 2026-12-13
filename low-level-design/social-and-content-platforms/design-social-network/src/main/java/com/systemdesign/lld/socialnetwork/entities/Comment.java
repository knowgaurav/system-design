package com.systemdesign.lld.socialnetwork.entities;

public record Comment(String author, String text) implements CommentableEntity {}
