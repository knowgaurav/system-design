package com.systemdesign.lld.amazon.strategies;

import com.systemdesign.lld.amazon.models.Account;

public record UPIPaymentStrategy(Account account) implements PaymentStrategy {
    public boolean charge(long amount) {
        return account.pay(amount);
    }
}
