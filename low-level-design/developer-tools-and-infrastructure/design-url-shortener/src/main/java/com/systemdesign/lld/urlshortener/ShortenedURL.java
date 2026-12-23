package com.systemdesign.lld.urlshortener;

import java.time.Instant;

public record ShortenedURL(String code, java.net.URI destination, Instant expires) {}
