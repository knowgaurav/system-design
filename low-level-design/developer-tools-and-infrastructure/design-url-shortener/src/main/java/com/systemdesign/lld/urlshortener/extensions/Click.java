package com.systemdesign.lld.urlshortener.extensions;

import com.systemdesign.lld.urlshortener.enums.EventType;

import java.time.Instant;

public record Click(String code, Instant time, String referrer, String client) {
    public EventType type() {
        return EventType.CLICKED;
    }
}
