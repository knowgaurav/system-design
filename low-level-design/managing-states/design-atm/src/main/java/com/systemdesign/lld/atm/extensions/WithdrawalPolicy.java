package com.systemdesign.lld.atm.extensions;

@FunctionalInterface
public interface WithdrawalPolicy {
    boolean permits(int amount, long balance);

    static WithdrawalPolicy ceiling(int limit) {
        return (amount, balance) -> amount <= limit && amount <= balance;
    }
}
