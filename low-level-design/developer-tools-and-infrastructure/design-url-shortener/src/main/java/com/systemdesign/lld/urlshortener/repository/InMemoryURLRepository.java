package com.systemdesign.lld.urlshortener.repository;

import com.systemdesign.lld.urlshortener.ShortenedURL;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class InMemoryURLRepository implements URLRepository {
    private final Map<String, ShortenedURL> data = new ConcurrentHashMap<>();

    public ShortenedURL get(String key) {
        return data.get(key);
    }

    public ShortenedURL putIfAbsent(String code, ShortenedURL target) {
        return data.putIfAbsent(code, target);
    }
}
