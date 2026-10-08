package com.systemdesign.concurrency.boundedbuffer;

import java.util.concurrent.ConcurrentHashMap;

import static com.systemdesign.concurrency.boundedbuffer.BoundedBufferDemo.race;

public final class BoundedBufferTest {

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Invariant failed");
    }

    public static void main(String[] args) throws Exception {
        exactlyOnce();
        fifo();
        System.out.println("Passed 2 checks for BoundedBuffer");
    }

    private static void exactlyOnce() throws Exception {
        var q = new BoundedBuffer<Integer>(2);
        var seen = ConcurrentHashMap.<Integer>newKeySet();
        race(100, i -> () -> {
            if (i < 50) q.produce(i);
            else check(seen.add(q.consume()));
        });
        check(seen.size() == 50 && q.size() == 0);
    }

    private static void fifo() throws Exception {
        var q = new BoundedBuffer<Integer>(2);
        q.produce(8);
        q.produce(7);
        check(q.consume() == 8 && q.consume() == 7);
    }
}
