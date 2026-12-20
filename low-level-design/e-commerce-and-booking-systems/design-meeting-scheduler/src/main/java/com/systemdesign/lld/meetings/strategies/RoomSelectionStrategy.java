package com.systemdesign.lld.meetings.strategies;

import java.util.Comparator;
import java.util.Map;

@FunctionalInterface
public interface RoomSelectionStrategy {
    Comparator<String> order(Map<String, Integer> capacities);
}
