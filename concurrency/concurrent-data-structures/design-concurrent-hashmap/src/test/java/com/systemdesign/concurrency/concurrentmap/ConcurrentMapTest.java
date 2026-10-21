package com.systemdesign.concurrency.concurrentmap;

import java.util.HashSet;
import java.util.concurrent.atomic.AtomicInteger;

import static com.systemdesign.concurrency.concurrentmap.ConcurrentMapDemo.race;

public final class ConcurrentMapTest {

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Invariant failed");
    }

    public static void main(String[] args) throws Exception {
        atomicFactory();
        resizeAndIterate();
        System.out.println("Passed 2 checks for ConcurrentMap");
    }

    private static void atomicFactory() throws Exception {
        var map = new ConcurrentMap<Integer, Integer>(4);
        var calls = new AtomicInteger();
        race(80, i -> () -> check(map.computeIfAbsent(-1, k -> calls.incrementAndGet()) == 1));
        check(calls.get() == 1 && map.putIfAbsent(-1, 2) == 1 && map.get(-1) == 1);
    }

    private static void resizeAndIterate() throws Exception {
        var map = new ConcurrentMap<Integer, Integer>(3);
        race(80, i -> () -> map.put(i, i));
        var it = map.iterator();
        race(80, i -> () -> check(map.remove(i) == i));
        var keys = new HashSet<Integer>();
        it.forEachRemaining(e -> keys.add(e.getKey()));
        check(keys.size() == 80 && map.size() == 0);
    }
}
