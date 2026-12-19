package com.systemdesign.lld.amazon.strategies;

@FunctionalInterface
public interface PaymentStrategy {
    boolean charge(long amount);
}
