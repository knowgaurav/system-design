package com.systemdesign.concurrency.webcrawler;

import java.net.URI;
import java.util.List;
import java.util.TreeSet;

public final class WebCrawlerDemo {
    public static void main(String[] args) throws Exception {
        var root = URI.create("https://example.test/");
        var crawler = new WebCrawler(3, 1, 10);
        var pages = crawler.crawl(List.of(root), u -> List.of(root, root.resolve("one"), root.resolve("two")));
        System.out.println(new TreeSet<>(pages));
    }
}
