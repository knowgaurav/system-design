package com.systemdesign.concurrency.threadsafecache;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

public final class ThreadSafeCacheDemo {
    public static void main(String[] args) throws Exception {
        var now = new AtomicLong();
        try (var cache = new ThreadSafeCache<String, String>(now::get)) {
            cache.put("pass", "valid", Duration.ofNanos(5));
            System.out.println(cache.get("pass"));
            now.set(5);
            System.out.println(cache.get("pass"));
        }
    }
}
