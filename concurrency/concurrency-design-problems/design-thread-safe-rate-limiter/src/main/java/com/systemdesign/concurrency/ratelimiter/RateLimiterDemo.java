package com.systemdesign.concurrency.ratelimiter;

import java.util.concurrent.atomic.AtomicLong;

public final class RateLimiterDemo {
    public static void main(String[] args) throws Exception {
        var now = new AtomicLong();
        var limiter = new RateLimiter(2, 2, now::get);
        System.out.println(limiter.tryAcquire("A", 2));
        System.out.println(limiter.tryAcquire("A", 1));
        now.set(500_000_000L);
        System.out.println(limiter.tryAcquire("A", 1));
    }
}
