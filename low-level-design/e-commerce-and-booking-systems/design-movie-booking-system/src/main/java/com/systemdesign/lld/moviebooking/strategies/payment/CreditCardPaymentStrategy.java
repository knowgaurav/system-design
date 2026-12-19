package com.systemdesign.lld.moviebooking.strategies.payment;

public final class CreditCardPaymentStrategy implements PaymentStrategy {
    private long balance;

    public CreditCardPaymentStrategy(long balance) {
        this.balance = balance;
    }

    public synchronized long balance() {
        return balance;
    }

    public synchronized boolean charge(long amount) {
        if (amount <= 0 || amount > balance) {
            return false;
        }
        balance -= amount;
        return true;
    }

    public synchronized void refund(long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException();
        }
        balance = Math.addExact(balance, amount);
    }
}
