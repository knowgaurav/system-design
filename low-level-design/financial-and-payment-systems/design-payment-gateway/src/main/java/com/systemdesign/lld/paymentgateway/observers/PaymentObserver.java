package com.systemdesign.lld.paymentgateway.observers;

import com.systemdesign.lld.paymentgateway.models.Transaction;

@FunctionalInterface
public interface PaymentObserver {
    void onEvent(Transaction event);
}
