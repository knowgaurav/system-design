package com.systemdesign.lld.library.entities;

public record Member(String name, int limit) {
    public Member {
        if (name.isBlank() || limit < 1) {
            throw new IllegalArgumentException();
        }
    }
}
