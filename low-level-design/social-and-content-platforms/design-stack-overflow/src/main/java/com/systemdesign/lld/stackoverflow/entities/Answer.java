package com.systemdesign.lld.stackoverflow.entities;

public record Answer(long id, String author, String text, int score, boolean accepted) {}
