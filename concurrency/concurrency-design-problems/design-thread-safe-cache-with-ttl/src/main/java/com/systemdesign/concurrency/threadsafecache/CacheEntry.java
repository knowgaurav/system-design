package com.systemdesign.concurrency.threadsafecache;

record CacheEntry<V>(V value, long deadline) {
    boolean liveAt(long now) {
        return now - deadline < 0;
    }
}
