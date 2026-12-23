package com.systemdesign.lld.urlshortener;

import com.systemdesign.lld.urlshortener.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.urlshortener.enums.EventType;
import com.systemdesign.lld.urlshortener.strategy.RandomStrategy;
import com.systemdesign.lld.urlshortener.strategy.UUIDStrategy;

import java.time.Instant;
import java.util.HashSet;

public final class UrlShortenerTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("aliasCollision", UrlShortenerTest::aliasCollision);
        run("expiry", UrlShortenerTest::expiry);
        run("base62Rollover", UrlShortenerTest::base62Rollover);
        run("analytics", UrlShortenerTest::analytics);
        run("alternativeKeys", UrlShortenerTest::alternativeKeys);
        run("duplicateUrl", ConcurrencyDemo::duplicateUrl);
        run("randomKeyAnalytics", UrlShortenerTest::randomKeyAnalytics);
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

    private static void aliasCollision() {
        var service = new URLShortenerService();
        service.custom("1", "https://example.org", Instant.MAX);
        var link = service.shorten("https://example.com/a", Instant.MAX);
        if (!(!link.code().equals("1"))) {
            throw new AssertionError("!link.code().equals(\"1\")");
        }
        assertThrows(
                IllegalArgumentException.class,
                () -> service.custom("1", "https://example.net", Instant.MAX));
        assertThrows(
                IllegalArgumentException.class, () -> service.shorten("file:///tmp", Instant.MAX));
    }

    private static void expiry() {
        var service = new URLShortenerService();
        var link = service.shorten("https://example.org", Instant.EPOCH);
        if (!(service.resolve(link.code(), Instant.MIN).orElseThrow().equals(link.destination()))) {
            throw new AssertionError(
                    "service.resolve(link.code(),Instant.MIN).orElseThrow().equals(link.destination())");
        }
        if (!(service.resolve(link.code(), Instant.EPOCH).isEmpty()
                && service.visits(link.code()) == 1)) {
            throw new AssertionError(
                    "service.resolve(link.code(),Instant.EPOCH).isEmpty()&&service.visits(link.code())==1");
        }
    }

    private static void base62Rollover() {
        var service = new URLShortenerService();
        var codes = new HashSet<String>();
        for (int i = 0; i < 62; i++) {
            codes.add(service.shorten("https://example.org", Instant.MAX).code());
        }
        if (!(codes.size() == 62 && codes.contains("10"))) {
            throw new AssertionError("codes.size()==62&&codes.contains(\"10\")");
        }
    }

    private static void assertThrows(Class<? extends RuntimeException> type, Runnable operation) {
        try {
            operation.run();
        } catch (RuntimeException error) {
            if (type.isInstance(error)) {
                return;
            }
            throw new AssertionError("Expected " + type.getSimpleName(), error);
        }
        throw new AssertionError("Expected " + type.getSimpleName());
    }

    private static void analytics() {
        var s = new URLShortenerService();
        s.custom("A", "https://example.org", Instant.EPOCH);
        s.visit("A", Instant.EPOCH, "ref", "web");
        check(s.clicks("A").isEmpty(), "s.clicks(\"A\").isEmpty()");
        s.visit("A", Instant.EPOCH.minusSeconds(1), "ref", "web");
        check(
                s.clicks("A").getFirst().referrer().equals("ref"),
                "s.clicks(\"A\").getFirst().referrer().equals(\"ref\")");
    }

    private static void alternativeKeys() {
        var s = new URLShortenerService(new UUIDStrategy());
        var link = s.shorten("https://example.org", Instant.MAX);
        check(
                s.resolve(link.code(), Instant.EPOCH).isPresent(),
                "s.resolve(link.code(),Instant.EPOCH).isPresent()");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void randomKeyAnalytics() {
        var service = new URLShortenerService(new RandomStrategy());
        var link = service.shorten("https://example.org/index", Instant.MAX);
        check(
                service.visit(link.code(), Instant.EPOCH, "mail", "mobile")
                        .orElseThrow()
                        .equals(link.destination()),
                "service.visit(link.code(),Instant.EPOCH,\"mail\",\"mobile\").orElseThrow().equals(link.destination())");
        check(
                service.clicks(link.code()).getFirst().type() == EventType.CLICKED,
                "service.clicks(link.code()).getFirst().type()==EventType.CLICKED");
    }
}
