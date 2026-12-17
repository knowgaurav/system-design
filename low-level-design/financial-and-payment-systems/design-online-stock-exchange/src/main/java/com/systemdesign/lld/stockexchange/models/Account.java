package com.systemdesign.lld.stockexchange.models;

import com.systemdesign.lld.stockexchange.enums.TransactionType;
import com.systemdesign.lld.stockexchange.exceptions.InsufficientFundsException;
import com.systemdesign.lld.stockexchange.exceptions.InsufficientStockException;

import java.util.HashMap;
import java.util.Map;

public final class Account {
    private long cash, realized;
    private final Map<String, Integer> holdings = new HashMap<>();
    private final Map<String, Long> cost = new HashMap<>();

    public Account(long cash) {
        if (cash < 0) {
            throw new IllegalArgumentException();
        }
        this.cash = cash;
    }

    public synchronized int units(String sym) {
        return holdings.getOrDefault(sym, 0);
    }

    public synchronized long cash() {
        return cash;
    }

    public synchronized long realized() {
        return realized;
    }

    public synchronized void fill(TransactionType side, int n, long price, String sym) {
        if (n <= 0 || price <= 0) {
            throw new IllegalArgumentException();
        }
        long amount = Math.multiplyExact(price, n), basis = cost.getOrDefault(sym, 0L);
        int held = units(sym);
        if (side == TransactionType.BUY) {
            if (amount > cash) {
                throw new InsufficientFundsException("Insufficient cash");
            }
            int total = Math.addExact(held, n);
            cost.put(sym, Math.addExact(basis, amount));
            holdings.put(sym, total);
            cash -= amount;
        } else {
            if (n > held) {
                throw new InsufficientStockException("Insufficient shares");
            }
            long used = basis / held * n + basis % held * n / held;
            long updated = Math.addExact(cash, amount);
            realized = Math.addExact(realized, amount - used);
            cash = updated;
            cost.put(sym, basis - used);
            holdings.put(sym, held - n);
        }
    }
}
