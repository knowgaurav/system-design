package com.systemdesign.lld.splitwise.observer;

import com.systemdesign.lld.splitwise.entities.Expense;
import com.systemdesign.lld.splitwise.strategy.ExpenseObserver;

import java.util.Objects;
import java.util.function.Consumer;

public final class EmailNotificationObserver implements ExpenseObserver {
    private final Consumer<Expense> sink;

    public EmailNotificationObserver(Consumer<Expense> sink) {
        this.sink = Objects.requireNonNull(sink);
    }

    public void onEvent(Expense event) {
        sink.accept(event);
    }
}
