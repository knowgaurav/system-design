package com.systemdesign.concurrency.webcrawler;

import java.net.URI;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.Executors;

public final class WebCrawler {
    private final int workers;
    private final int perHost;
    private final int limit;
    private volatile boolean stopped;

    public WebCrawler(int workers, int perHost, int limit) {
        if (workers < 1 || perHost < 1 || limit < 1) throw new IllegalArgumentException();
        this.workers = workers;
        this.perHost = perHost;
        this.limit = limit;
    }

    public void shutdown() {
        stopped = true;
    }

    public Set<URI> crawl(List<URI> seeds, PageFetcher fetch) throws InterruptedException, ExecutionException {
        var seen = new HashSet<URI>();
        var done = new HashSet<URI>();
        var pending = new ArrayDeque<URI>();
        var active = new HashMap<String, Integer>();
        discover(seeds, seen, pending);
        try (var pool = Executors.newFixedThreadPool(workers)) {
            var results = new ExecutorCompletionService<Page>(pool);
            int running = 0;
            while (!pending.isEmpty() || running > 0) {
                int candidates = pending.size();
                while (!stopped && running < workers && candidates-- > 0) {
                    URI url = pending.removeFirst();
                    String host = host(url);
                    if (active.getOrDefault(host, 0) >= perHost) {
                        pending.addLast(url);
                        continue;
                    }
                    active.merge(host, 1, Integer::sum);
                    results.submit(() -> new Page(url, List.copyOf(fetch.links(url))));
                    running++;
                }
                if (running == 0) break;
                Page page = results.take().get();
                running--;
                active.merge(host(page.url()), -1, Integer::sum);
                done.add(page.url());
                if (!stopped) discover(page.links(), seen, pending);
            }
        }
        return Set.copyOf(done);
    }

    private void discover(List<URI> links, Set<URI> seen, Deque<URI> pending) {
        for (URI url : links) {
            if (seen.size() == limit) break;
            if (url.getHost() != null && seen.add(url)) pending.addLast(url);
        }
    }

    private static String host(URI uri) {
        return uri.getHost().toLowerCase(Locale.ROOT);
    }

    private record Page(URI url, List<URI> links) {}
}
