package com.systemdesign.lld.amazon.models;

import java.util.concurrent.atomic.AtomicLong;

public final class Account {
    private final AtomicLong balance;

    public Account(long funds) {
        balance = new AtomicLong(funds);
    }

    public boolean pay(long n) {
        if (n < 0) {
            throw new IllegalArgumentException();
        }
        return balance.getAndUpdate(old -> old >= n ? old - n : old) >= n;
    }
}
