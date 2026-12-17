package com.systemdesign.lld.paymentgateway.extensions;

import com.systemdesign.lld.paymentgateway.PaymentGatewayService;
import com.systemdesign.lld.paymentgateway.models.PaymentRequest;
import com.systemdesign.lld.paymentgateway.models.PaymentResponse;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class RetryingCheckout {
    private final PaymentGatewayService gateway;
    private final Map<String, Instant> retryAt = new HashMap<>();
    private final Map<String, Integer> failures = new HashMap<>();

    public RetryingCheckout(PaymentGatewayService gateway) {
        this.gateway = gateway;
    }

    public synchronized Optional<PaymentResponse> submit(PaymentRequest request, Instant now) {
        String key = request.id();
        long cents = request.converted();
        if (failures.getOrDefault(key, 0) >= 4) {
            throw new IllegalStateException("Retries exhausted");
        }
        if (now.isBefore(retryAt.getOrDefault(key, Instant.MIN))) {
            return Optional.empty();
        }
        try {
            return Optional.of(gateway.pay(key, request.token(), cents));
        } catch (TransientFailure unavailable) {
            int n = failures.merge(key, 1, Integer::sum);
            retryAt.put(key, now.plusSeconds(1L << (n - 1)));
            return Optional.empty();
        }
    }

    public static final class TransientFailure extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }
}
