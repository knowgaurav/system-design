package com.systemdesign.lld.stackoverflow.entities;

public record Comment(String author, String text) implements Content {}
