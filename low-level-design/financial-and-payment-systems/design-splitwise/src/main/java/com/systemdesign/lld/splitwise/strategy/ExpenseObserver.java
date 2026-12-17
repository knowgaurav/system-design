package com.systemdesign.lld.splitwise.strategy;

import com.systemdesign.lld.splitwise.entities.Expense;

@FunctionalInterface
public interface ExpenseObserver {
    void onEvent(Expense event);
}
