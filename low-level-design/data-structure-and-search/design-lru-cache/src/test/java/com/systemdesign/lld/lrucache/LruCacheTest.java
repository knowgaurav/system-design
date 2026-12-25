package com.systemdesign.lld.lrucache;

public class LruCacheTest {
    public static void main(String[] args) throws Exception {
        if (!LruCacheTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var cache = new LRUCache<Integer, String>(2);
        cache.put(1, "one");
        cache.put(2, "two");
        assert "one".equals(cache.get(1));
        cache.put(3, "three");
        assert cache.get(2) == null;
        cache.put(1, "new");
        assert "new".equals(cache.get(1));
        assert "three".equals(cache.get(3));
        System.out.println("Passed — Read promotion, overwrite and eviction");
    }
}
