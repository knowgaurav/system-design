package com.systemdesign.lld.splitwise.extensions;

import com.systemdesign.lld.splitwise.BalanceSheet;
import com.systemdesign.lld.splitwise.entities.Expense;

import java.time.LocalDate;

public final class Recurring {
    private LocalDate due;
    private final int interval;
    private final Expense expense;
    private final BalanceSheet ledger;

    public Recurring(BalanceSheet ledger, Expense expense, LocalDate due, int days) {
        if (days < 1) {
            throw new IllegalArgumentException();
        }
        this.ledger = ledger;
        this.expense = expense;
        this.due = due;
        interval = days;
    }

    public synchronized int postThrough(LocalDate date) {
        int n = 0;
        while (!due.isAfter(date)) {
            var next = due.plusDays(interval);
            ledger.expense(expense.payer(), expense.shares());
            due = next;
            n++;
        }
        return n;
    }
}
