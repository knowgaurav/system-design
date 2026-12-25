package com.systemdesign.lld.lrucache;

import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Self-contained tests for {@link LruCache}, covering core LRU edge cases
 * and concurrent access under Java 25 Virtual Threads.
 */
public final class LruCacheTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("Running LruCacheTest...");

        run("basicPutAndGet", LruCacheTest::testBasicPutAndGet);
        run("evictsLeastRecentlyUsed", LruCacheTest::testEvictsLeastRecentlyUsed);
        run("getPromotesRecency", LruCacheTest::testGetPromotesRecency);
        run("updateExistingKeyPromotesWithoutEviction", LruCacheTest::testUpdateExistingKey);
        run("capacityOneBoundary", LruCacheTest::testCapacityOne);
        run("removeFreesSlot", LruCacheTest::testRemove);
        run("clearResetsCache", LruCacheTest::testClear);
        run("invalidArguments", LruCacheTest::testInvalidArguments);
        run("concurrentAccessStress", LruCacheTest::testConcurrentAccess);

        System.out.printf("%nResults: %d passed, %d failed%n", passed, failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void testBasicPutAndGet() {
        LruCache<String, Integer> cache = new LruCache<>(3);
        assertEquals(null, cache.get("missing"), "miss should return null");

        cache.put("a", 1);
        cache.put("b", 2);
        assertEquals(1, cache.get("a"), "get(a)");
        assertEquals(2, cache.get("b"), "get(b)");
        assertEquals(2, cache.size(), "size");
    }

    private static void testEvictsLeastRecentlyUsed() {
        LruCache<Integer, String> cache = new LruCache<>(2);
        cache.put(1, "one");
        cache.put(2, "two");
        cache.put(3, "three"); // evicts 1

        assertEquals(null, cache.get(1), "1 should be evicted");
        assertEquals("two", cache.get(2), "2 should remain");
        assertEquals("three", cache.get(3), "3 should remain");
        assertEquals(2, cache.size(), "size stays at capacity");
    }

    private static void testGetPromotesRecency() {
        LruCache<Integer, String> cache = new LruCache<>(2);
        cache.put(1, "one");
        cache.put(2, "two");
        assertEquals("one", cache.get(1), "accessing 1 makes it MRU");

        cache.put(3, "three"); // evicts 2, not 1
        assertEquals(null, cache.get(2), "2 should be evicted");
        assertEquals("one", cache.get(1), "1 should remain");
        assertEquals("three", cache.get(3), "3 should remain");
    }

    private static void testUpdateExistingKey() {
        LruCache<Integer, String> cache = new LruCache<>(2);
        cache.put(1, "v1");
        cache.put(2, "v2");
        cache.put(1, "v1-new"); // promotes 1 without eviction

        assertEquals(2, cache.size(), "size unchanged after update");
        cache.put(3, "v3"); // evicts 2, not 1
        assertEquals(null, cache.get(2), "2 should be evicted");
        assertEquals("v1-new", cache.get(1), "updated value retained");
    }

    private static void testCapacityOne() {
        LruCache<String, String> cache = new LruCache<>(1);
        cache.put("a", "alpha");
        assertEquals("alpha", cache.get("a"), "hit on capacity=1");

        cache.put("b", "beta");
        assertEquals(null, cache.get("a"), "a evicted");
        assertEquals("beta", cache.get("b"), "b present");
        assertEquals(1, cache.size(), "size remains 1");
    }

    private static void testRemove() {
        LruCache<Integer, String> cache = new LruCache<>(2);
        cache.put(1, "one");
        cache.put(2, "two");

        assertEquals("one", cache.remove(1), "remove returns old value");
        assertEquals(null, cache.remove(99), "remove missing returns null");
        assertEquals(1, cache.size(), "size decremented");

        cache.put(3, "three"); // fits without evicting 2
        assertEquals("two", cache.get(2), "2 still present");
        assertEquals("three", cache.get(3), "3 present");
    }

    private static void testClear() {
        LruCache<Integer, Integer> cache = new LruCache<>(2);
        cache.put(1, 10);
        cache.put(2, 20);
        cache.clear();

        assertEquals(0, cache.size(), "size 0 after clear");
        assertEquals(null, cache.get(1), "1 removed");
        cache.put(3, 30);
        assertEquals(30, cache.get(3), "reusable after clear");
    }

    private static void testInvalidArguments() {
        assertThrows(IllegalArgumentException.class, () -> new LruCache<>(0), "capacity 0");
        assertThrows(IllegalArgumentException.class, () -> new LruCache<>(-1), "negative capacity");

        LruCache<String, String> cache = new LruCache<>(2);
        assertThrows(NullPointerException.class, () -> cache.put(null, "v"), "null key");
        assertThrows(NullPointerException.class, () -> cache.put("k", null), "null value");
        assertThrows(NullPointerException.class, () -> cache.get(null), "null get");
        assertThrows(NullPointerException.class, () -> cache.remove(null), "null remove");
    }

    private static void testConcurrentAccess() {
        final int capacity = 64;
        final int threads = 16;
        final int opsPerThread = 10_000;

        LruCache<Integer, Integer> cache = new LruCache<>(capacity);
        CountDownLatch start = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>();

        try (ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int t = 0; t < threads; t++) {
                pool.submit(() -> {
                    try {
                        start.await();
                        ThreadLocalRandom rng = ThreadLocalRandom.current();
                        for (int i = 0; i < opsPerThread; i++) {
                            int key = rng.nextInt(256);
                            int op = rng.nextInt(10);
                            if (op < 6) {
                                cache.get(key);
                            } else if (op < 9) {
                                cache.put(key, key * 10);
                            } else {
                                cache.remove(key);
                            }
                            if (cache.size() > capacity) {
                                throw new AssertionError("Size exceeded capacity: " + cache.size());
                            }
                        }
                    } catch (Throwable ex) {
                        error.compareAndSet(null, ex);
                    }
                });
            }
            start.countDown();
        }

        if (error.get() != null) {
            throw new AssertionError("Concurrency test failed", error.get());
        }
        assertTrue(cache.size() <= capacity, "final size <= capacity");
    }

    private static void run(String name, Runnable test) {
        try {
            test.run();
            passed++;
            System.out.println("  [PASS] " + name);
        } catch (Throwable t) {
            failed++;
            System.out.println("  [FAIL] " + name + ": " + t.getMessage());
        }
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError(msg);
        }
    }

    private static void assertEquals(Object expected, Object actual, String msg) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(msg + " (expected=" + expected + ", actual=" + actual + ")");
        }
    }

    private static void assertThrows(Class<? extends Throwable> type, Runnable action, String msg) {
        try {
            action.run();
        } catch (Throwable t) {
            if (type.isInstance(t)) {
                return;
            }
            throw new AssertionError(msg + " (expected " + type.getSimpleName() + ", got " + t.getClass().getSimpleName() + ")");
        }
        throw new AssertionError(msg + " (expected " + type.getSimpleName() + ")");
    }
}
