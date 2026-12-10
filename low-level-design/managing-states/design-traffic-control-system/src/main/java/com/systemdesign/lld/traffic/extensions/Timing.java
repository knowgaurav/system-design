package com.systemdesign.lld.traffic.extensions;

@FunctionalInterface
public interface Timing {
    int duration(int base, int waiting);

    Timing FIXED = (base, waiting) -> base;
    Timing ADAPTIVE = (base, waiting) -> Math.addExact(base, Math.min(base, waiting));
}
