package com.systemdesign.lld.urlshortener.strategy;

import java.util.UUID;

public final class UUIDStrategy implements KeyGenerationStrategy {
    public String key(long sequence) {
        return UUID.randomUUID().toString();
    }
}
