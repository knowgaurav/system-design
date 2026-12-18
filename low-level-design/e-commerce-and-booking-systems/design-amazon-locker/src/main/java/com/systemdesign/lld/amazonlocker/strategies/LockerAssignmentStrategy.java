package com.systemdesign.lld.amazonlocker.strategies;

import com.systemdesign.lld.amazonlocker.enums.LockerSize;

import java.util.Comparator;
import java.util.Map;

@FunctionalInterface
public interface LockerAssignmentStrategy {
    Comparator<String> order(Map<String, LockerSize> sizes);
}
