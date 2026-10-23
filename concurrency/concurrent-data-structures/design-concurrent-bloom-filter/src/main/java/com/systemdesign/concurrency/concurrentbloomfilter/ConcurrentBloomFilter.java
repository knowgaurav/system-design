package com.systemdesign.concurrency.concurrentbloomfilter;

import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicLongArray;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public final class ConcurrentBloomFilter {
    private final AtomicLongArray words;
    private final int bits;
    private final int probes;
    private final AtomicLong additions = new AtomicLong();
    private final ReentrantReadWriteLock lifecycle = new ReentrantReadWriteLock(true);

    public ConcurrentBloomFilter(int bits, int probes) {
        if (bits <= 0 || probes <= 0) throw new IllegalArgumentException();
        this.bits = bits;
        this.probes = probes;
        words = new AtomicLongArray((bits - 1) / 64 + 1);
    }

    public void add(String key) {
        access(key, true);
    }

    public boolean mightContain(String key) {
        return access(key, false);
    }

    private boolean access(String key, boolean insert) {
        long first = key.hashCode();
        long step = 1;
        for (int i = 0; i < key.length(); i++) step = step * 131 + key.charAt(i);
        step |= 1L;
        lifecycle.readLock().lock();
        try {
            for (int i = 0; i < probes; i++) {
                int bit = Math.floorMod(first + i * step, bits);
                long mask = 1L << (bit % 64);
                int index = bit / 64;
                if (insert) words.getAndUpdate(index, old -> old | mask);
                else if ((words.get(index) & mask) == 0) return false;
            }
            if (insert) additions.incrementAndGet();
            return true;
        } finally {
            lifecycle.readLock().unlock();
        }
    }

    public long approximateCount() {
        return additions.get();
    }

    public void clear() {
        lifecycle.writeLock().lock();
        try {
            for (int i = 0; i < words.length(); i++) words.set(i, 0L);
            additions.set(0);
        } finally {
            lifecycle.writeLock().unlock();
        }
    }
}
