package com.systemdesign.lld.urlshortener;

interface KeyGenerationStrategy {
    String generateKey(long id);
}
