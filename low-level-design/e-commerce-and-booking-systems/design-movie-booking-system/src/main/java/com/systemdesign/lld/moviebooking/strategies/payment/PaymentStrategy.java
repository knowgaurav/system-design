package com.systemdesign.lld.moviebooking;

interface PaymentStrategy {
    Payment pay(double amount);
    void refund(Payment payment);
}
