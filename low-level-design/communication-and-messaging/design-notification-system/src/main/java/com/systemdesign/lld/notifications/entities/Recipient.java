package com.systemdesign.lld.notifications.entities;

public record Recipient(String name) {
    public Recipient {
        if (name.isBlank()) {
            throw new IllegalArgumentException();
        }
    }
}
