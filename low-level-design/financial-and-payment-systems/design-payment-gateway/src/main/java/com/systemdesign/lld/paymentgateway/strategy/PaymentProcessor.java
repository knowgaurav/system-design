package com.systemdesign.lld.paymentgateway.strategy;

public interface PaymentProcessor {
    boolean charge(String key, String token, long cents);

    boolean refund(String key, long cents);
}
