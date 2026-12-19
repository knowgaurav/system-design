package com.systemdesign.lld.amazon;

interface PaymentStrategy {
    boolean pay(double amount);
}
