package com.systemdesign.lld.urlshortener;

interface Observer {
    void update(EventType type, ShortenedURL url);
}
