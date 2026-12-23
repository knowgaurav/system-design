package com.systemdesign.lld.urlshortener.strategy;

@FunctionalInterface
public interface KeyGenerationStrategy {
    String key(long sequence);
}
