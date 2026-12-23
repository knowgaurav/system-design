package com.systemdesign.lld.ratelimiter;

import com.systemdesign.lld.ratelimiter.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.ratelimiter.extensions.SlidingWindow;
import com.systemdesign.lld.ratelimiter.service.RateLimiterService;
import com.systemdesign.lld.ratelimiter.strategies.FixedWindowStrategy;
import com.systemdesign.lld.ratelimiter.strategies.TokenBucketStrategy;

import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public final class RateLimiterTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("windowBoundary", RateLimiterTest::windowBoundary);
        run("concurrentQuota", RateLimiterTest::concurrentQuota);
        run("denialsDoNotExtendWindow", RateLimiterTest::denialsDoNotExtendWindow);
        run("refill", RateLimiterTest::refill);
        run("liveChange", RateLimiterTest::liveChange);
        run("refillRace", ConcurrencyDemo::refillRace);
        System.out.printf("Results: %d passed, %d failed%n", passed, failed);
        if (failed != 0) {
            throw new AssertionError(failed + " test(s) failed");
        }
    }

    private static void run(String name, Runnable test) {
        try {
            test.run();
            passed++;
            System.out.println("  [PASS] " + name);
        } catch (AssertionError | RuntimeException failure) {
            failed++;
            System.err.println("  [FAIL] " + name);
            failure.printStackTrace();
        }
    }

    private static void windowBoundary() {
        var time = new AtomicLong();
        var limiter = new RateLimiterService(2, Duration.ofNanos(10), time::get);
        if (!(limiter.allow("A"))) {
            throw new AssertionError("limiter.allow(\"A\")");
        }
        time.set(5);
        if (!(limiter.allow("A") && !limiter.allow("A") && limiter.allow("B"))) {
            throw new AssertionError(
                    "limiter.allow(\"A\")&&!limiter.allow(\"A\")&&limiter.allow(\"B\")");
        }
        time.set(10);
        limiter.prune();
        if (!(limiter.allow("A") && !limiter.allow("A"))) {
            throw new AssertionError("limiter.allow(\"A\")&&!limiter.allow(\"A\")");
        }
    }

    private static void concurrentQuota() {
        var limiter = new RateLimiterService(5, Duration.ofSeconds(1), () -> 0);
        var accepted = new AtomicInteger();
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 100; i++) {
                pool.execute(
                        () -> {
                            if (limiter.allow("A")) {
                                accepted.incrementAndGet();
                            }
                        });
            }
        }
        if (!(accepted.get() == 5)) {
            throw new AssertionError("accepted.get()==5");
        }
    }

    private static void denialsDoNotExtendWindow() {
        var time = new AtomicLong();
        var limiter = new RateLimiterService(1, Duration.ofNanos(8), time::get);
        if (!(limiter.allow("A"))) {
            throw new AssertionError("limiter.allow(\"A\")");
        }
        time.set(7);
        if (!(!limiter.allow("A"))) {
            throw new AssertionError("!limiter.allow(\"A\")");
        }
        time.set(8);
        if (!(limiter.allow("A"))) {
            throw new AssertionError("limiter.allow(\"A\")");
        }
    }

    private static void refill() {
        var bucket = new TokenBucketStrategy(2, Duration.ofNanos(10));
        check(
                bucket.allow("a", 0)
                        && bucket.allow("a", 0)
                        && !bucket.allow("a", 4)
                        && bucket.allow("a", 5),
                "bucket.allow(\"a\",0)&&bucket.allow(\"a\",0)&&!bucket.allow(\"a\",4)&&bucket.allow(\"a\",5)");
    }

    private static void liveChange() {
        var service = new RateLimiterService(1, Duration.ofSeconds(1), () -> 0L);
        service.tier("free", new FixedWindowStrategy(1, Duration.ofSeconds(1)));
        service.assign("X", "free");
        check(
                service.request("X") && !service.request("X"),
                "service.request(\"X\")&&!service.request(\"X\")");
        service.configure("X", new SlidingWindow(3, Duration.ofSeconds(1)));
        check(
                service.request("X") && service.request("X"),
                "service.request(\"X\")&&service.request(\"X\")");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
