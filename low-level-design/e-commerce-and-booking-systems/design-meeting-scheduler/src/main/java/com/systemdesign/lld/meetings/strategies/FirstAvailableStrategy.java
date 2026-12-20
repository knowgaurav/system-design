package com.systemdesign.lld.meetings.strategies;

import java.util.Comparator;
import java.util.Map;

public final class FirstAvailableStrategy implements RoomSelectionStrategy {
    public Comparator<String> order(Map<String, Integer> rooms) {
        return Comparator.naturalOrder();
    }
}
