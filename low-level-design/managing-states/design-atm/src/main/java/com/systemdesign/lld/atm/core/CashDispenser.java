package com.systemdesign.lld.atm.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.IntPredicate;

public final class CashDispenser {
    private final Map<Integer, Integer> notes = new TreeMap<>(Comparator.reverseOrder());

    public synchronized void refill(int unit, int count) {
        if (unit < 1 || count < 1) {
            throw new IllegalArgumentException();
        }
        notes.merge(unit, count, Math::addExact);
    }

    public synchronized Map<Integer, Integer> dispense(int amount, IntPredicate debit) {
        if (amount <= 0) {
            throw new IllegalArgumentException();
        }
        Map<Integer, Integer> result = new TreeMap<>();
        if (!allocate(new ArrayList<>(notes.keySet()), 0, amount, result) || !debit.test(amount)) {
            throw new IllegalStateException("Cannot dispense");
        }
        result.forEach((n, c) -> notes.merge(n, -c, Integer::sum));
        return Map.copyOf(result);
    }

    private boolean allocate(
            List<Integer> units, int index, int amount, Map<Integer, Integer> result) {
        if (amount == 0) {
            return true;
        }
        if (index == units.size()) {
            return false;
        }
        int unit = units.get(index);
        for (int n = Math.min(notes.get(unit), amount / unit); n >= 0; n--) {
            if (allocate(units, index + 1, amount - unit * n, result)) {
                if (n > 0) {
                    result.put(unit, n);
                }
                return true;
            }
        }
        return false;
    }
}
