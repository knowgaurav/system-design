package com.systemdesign.lld.paymentgateway.factory;

import com.systemdesign.lld.paymentgateway.enums.PaymentEnums;
import com.systemdesign.lld.paymentgateway.strategy.PaymentProcessor;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class PaymentProcessorFactory {
    private final Map<PaymentEnums, PaymentProcessor> providers = new ConcurrentHashMap<>();

    public void register(PaymentEnums method, PaymentProcessor provider) {
        providers.put(method, provider);
    }

    public PaymentProcessor get(PaymentEnums method) {
        return Optional.ofNullable(providers.get(method)).orElseThrow();
    }
}
