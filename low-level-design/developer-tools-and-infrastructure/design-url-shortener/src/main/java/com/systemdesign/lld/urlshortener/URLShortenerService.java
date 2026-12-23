package com.systemdesign.lld.urlshortener;

import com.systemdesign.lld.urlshortener.extensions.Click;
import com.systemdesign.lld.urlshortener.observer.AnalyticsService;
import com.systemdesign.lld.urlshortener.repository.InMemoryURLRepository;
import com.systemdesign.lld.urlshortener.repository.URLRepository;
import com.systemdesign.lld.urlshortener.strategy.Base62Strategy;
import com.systemdesign.lld.urlshortener.strategy.KeyGenerationStrategy;

import java.net.URI;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Generated and user-defined aliases share a namespace. Codes are never recycled. */
public final class URLShortenerService {
    private static final String ALPHABET =
            "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private final URLRepository links = new InMemoryURLRepository();
    private final Map<String, Long> visits = new HashMap<>();
    private long sequence;

    public static String encode(long value) {
        StringBuilder code = new StringBuilder();
        do {
            code.append(ALPHABET.charAt((int) (value % 62)));
            value /= 62;
        } while (value > 0);
        return code.reverse().toString();
    }

    public synchronized ShortenedURL shorten(String url, Instant expires) {
        String code;
        int retries = 0;
        do {
            if (++retries > 1000) {
                throw new IllegalStateException("No unique key");
            }
            code = strategy.key(++sequence);
        } while (links.containsKey(code));
        return custom(code, url, expires);
    }

    public synchronized ShortenedURL custom(String code, String url, Instant expires) {
        var uri = java.net.URI.create(url);
        if (uri.getHost() == null
                || !("https".equalsIgnoreCase(uri.getScheme())
                        || "http".equalsIgnoreCase(uri.getScheme()))
                || !code.matches("[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException("Invalid link");
        }
        var link = new ShortenedURL(code, uri, Objects.requireNonNull(expires));
        if (links.putIfAbsent(code, link) != null) {
            throw new IllegalArgumentException("Alias taken");
        }
        return link;
    }

    public synchronized Optional<java.net.URI> resolve(String code, Instant now) {
        var link = links.get(code);
        if (link == null || !now.isBefore(link.expires())) {
            return Optional.empty();
        }
        visits.merge(code, 1L, Long::sum);
        return Optional.of(link.destination());
    }

    public synchronized long visits(String code) {
        return visits.getOrDefault(code, 0L);
    }

    private final Map<List<String>, ShortenedURL> generated = new HashMap<>();
    private final KeyGenerationStrategy strategy;
    private final AnalyticsService analytics = new AnalyticsService();

    public URLShortenerService() {
        this(new Base62Strategy());
    }

    public URLShortenerService(KeyGenerationStrategy strategy) {
        this.strategy = Objects.requireNonNull(strategy);
    }

    public synchronized ShortenedURL canonical(String url, Instant expiry) {
        return generated.computeIfAbsent(
                List.of(url, expiry.toString()), k -> shorten(url, expiry));
    }

    public synchronized Optional<URI> visit(
            String code, Instant now, String referrer, String client) {
        var url = resolve(code, now);
        if (url.isPresent()) {
            analytics.onEvent(new Click(code, now, referrer, client));
        }
        return url;
    }

    public List<Click> clicks(String code) {
        return analytics.clicks(code);
    }
}
