package com.systemdesign.lld.splitwise.entities;

import java.util.Map;

public record Expense(String payer, Map<String, Long> shares) {
    public Expense {
        shares = Map.copyOf(shares);
    }
}
