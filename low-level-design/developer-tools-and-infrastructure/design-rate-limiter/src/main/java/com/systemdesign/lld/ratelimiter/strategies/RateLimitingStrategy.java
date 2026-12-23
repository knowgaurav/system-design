package com.systemdesign.lld.ratelimiter.strategies;

@FunctionalInterface
public interface RateLimitingStrategy {
    boolean allow(String key, long now);
}
