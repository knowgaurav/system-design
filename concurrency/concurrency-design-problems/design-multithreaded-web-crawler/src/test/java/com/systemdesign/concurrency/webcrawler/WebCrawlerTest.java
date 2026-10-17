package com.systemdesign.concurrency.webcrawler;

import java.net.URI;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public final class WebCrawlerTest {

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Invariant failed");
    }

    public static void main(String[] args) throws Exception {
        cyclesAndHostLimit();
        stopDrainsActiveWork();
        System.out.println("Passed 2 checks for WebCrawler");
    }

    private static void cyclesAndHostLimit() throws Exception {
        var a = URI.create("https://a.test/");
        var b = URI.create("https://b.test/");
        var barrier = new CyclicBarrier(2);
        var active = new AtomicInteger();
        var calls = new AtomicInteger();
        var pages = new WebCrawler(3, 1, 10).crawl(List.of(a, a.resolve("x"), b), url -> {
            boolean firstHost = url.getHost().equals("a.test");
            if (firstHost) check(active.incrementAndGet() == 1);
            calls.incrementAndGet();
            if (url.equals(a) || url.equals(b)) barrier.await(5, TimeUnit.SECONDS);
            if (firstHost) active.decrementAndGet();
            return List.of(a, b, a.resolve("x"));
        });
        check(calls.get() == 3 && pages.size() == 3);
    }

    private static void stopDrainsActiveWork() throws Exception {
        var root = URI.create("https://example.test/");
        var crawler = new WebCrawler(1, 1, 2);
        check(crawler.crawl(List.of(root), u -> {
            crawler.shutdown();
            return List.of(root.resolve("next"));
        }).equals(Set.of(root)));
    }
}
