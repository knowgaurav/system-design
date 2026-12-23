package com.systemdesign.lld.urlshortener;

import java.time.Instant;

public final class URLShortenerDemo {
    public static void main(String[] args) throws Exception {
        var service = new URLShortenerService();
        service.custom("help", "https://example.org/help", Instant.MAX);
        service.visit("help", Instant.EPOCH, "docs", "web");
        System.out.println(service.clicks("help"));
    }
}
