package com.systemdesign.lld.library.extensions;

@FunctionalInterface
public interface FinePolicy {
    long charge(long days);

    static FinePolicy daily(long cents) {
        if (cents < 0) {
            throw new IllegalArgumentException();
        }
        return days -> Math.multiplyExact(days, cents);
    }
}
