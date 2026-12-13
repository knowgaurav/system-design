package com.systemdesign.lld.socialnetwork.entities;

public record Post(long id, String author, String text, int likes) implements CommentableEntity {}
