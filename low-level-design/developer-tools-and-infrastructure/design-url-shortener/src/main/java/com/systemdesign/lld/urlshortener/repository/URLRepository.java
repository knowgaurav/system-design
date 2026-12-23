package com.systemdesign.lld.urlshortener;

import java.util.Optional;

interface URLRepository {
    void save(ShortenedURL url);
    Optional<ShortenedURL> findByKey(String key);
    Optional<String> findKeyByLongURL(String longURL);
    long getNextId();
    boolean existsByKey(String key);
}
