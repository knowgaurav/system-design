package com.systemdesign.lld.moviebooking.strategies.payment;

public interface PaymentStrategy {
    boolean charge(long amount);

    void refund(long amount);
}
