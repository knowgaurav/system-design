package com.systemdesign.lld.ratelimiter;

interface RateLimitingStrategy {
    boolean allowRequest(String userId);
}
