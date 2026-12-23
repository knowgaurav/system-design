package com.systemdesign.lld.ratelimiter;

import com.systemdesign.lld.ratelimiter.service.RateLimiterService;
import com.systemdesign.lld.ratelimiter.strategies.TokenBucketStrategy;

import java.time.Duration;

public final class RateLimiterDemo {
    public static void main(String[] args) throws Exception {
        var service = new RateLimiterService(2, Duration.ofSeconds(1), () -> 0L);
        service.tier("trial", new TokenBucketStrategy(1, Duration.ofSeconds(1)));
        service.assign("Sam", "trial");
        System.out.println("First call = " + service.request("Sam"));
        System.out.println("Burst = " + service.request("Sam"));
    }
}
