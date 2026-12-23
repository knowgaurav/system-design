package com.systemdesign.lld.urlshortener.strategy;

import com.systemdesign.lld.urlshortener.URLShortenerService;

import java.util.Random;

public final class RandomStrategy implements KeyGenerationStrategy {
    private final Random random = new Random();

    public String key(long sequence) {
        return URLShortenerService.encode(random.nextLong(1, Long.MAX_VALUE));
    }
}
