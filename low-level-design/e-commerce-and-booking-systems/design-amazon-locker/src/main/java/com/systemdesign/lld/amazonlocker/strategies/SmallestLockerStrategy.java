package com.systemdesign.lld.amazonlocker.strategies;

import com.systemdesign.lld.amazonlocker.enums.LockerSize;

import java.util.Comparator;
import java.util.Map;

public final class SmallestLockerStrategy implements LockerAssignmentStrategy {
    public Comparator<String> order(Map<String, LockerSize> sizes) {
        return Comparator.<String, LockerSize>comparing(sizes::get).thenComparing(id -> id);
    }
}
