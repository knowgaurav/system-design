package com.systemdesign.lld.paymentgateway.strategy;

import java.util.HashMap;
import java.util.Map;

public class PaymentProcessors implements PaymentProcessor {
    private final Map<String, Long> available = new HashMap<>();

    public synchronized boolean charge(String key, String token, long amount) {
        if (amount <= 0 || token.isBlank()) {
            return false;
        }
        return available.putIfAbsent(key, amount) == null;
    }

    public synchronized boolean refund(String key, long amount) {
        if (amount <= 0 || amount > available.getOrDefault(key, 0L)) {
            return false;
        }
        available.merge(key, -amount, Long::sum);
        return true;
    }
}
