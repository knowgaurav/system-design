package com.systemdesign.lld.amazon.strategies;

import java.util.function.LongPredicate;

public record CreditCardPaymentStrategy(LongPredicate authorize) implements PaymentStrategy {
    public boolean charge(long amount) {
        return authorize.test(amount);
    }
}
