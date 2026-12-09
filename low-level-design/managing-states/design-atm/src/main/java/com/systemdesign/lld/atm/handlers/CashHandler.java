package com.systemdesign.lld.atm.handlers;

import java.util.Map;
import java.util.function.IntPredicate;

@FunctionalInterface
public interface CashHandler {
    Map<Integer, Integer> withdraw(int amount, IntPredicate authorize);
}
