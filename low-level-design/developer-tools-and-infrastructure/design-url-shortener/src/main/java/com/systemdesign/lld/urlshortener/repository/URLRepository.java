package com.systemdesign.lld.urlshortener.repository;

import com.systemdesign.lld.urlshortener.ShortenedURL;

public interface URLRepository {
    ShortenedURL get(String code);

    ShortenedURL putIfAbsent(String code, ShortenedURL target);

    default boolean containsKey(String code) {
        return get(code) != null;
    }
}
