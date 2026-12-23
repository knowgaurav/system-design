package com.systemdesign.lld.urlshortener.strategy;

import com.systemdesign.lld.urlshortener.URLShortenerService;

public final class Base62Strategy implements KeyGenerationStrategy {
    public String key(long sequence) {
        return URLShortenerService.encode(sequence);
    }
}
