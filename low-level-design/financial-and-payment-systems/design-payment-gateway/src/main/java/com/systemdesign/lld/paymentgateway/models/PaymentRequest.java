package com.systemdesign.lld.paymentgateway.models;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record PaymentRequest(
        String id, String token, long cents, String currency, BigDecimal rate) {
    public PaymentRequest {
        if (rate.signum() <= 0 || cents <= 0 || currency.isBlank()) {
            throw new IllegalArgumentException();
        }
    }

    public long converted() {
        return rate.multiply(BigDecimal.valueOf(cents))
                .setScale(0, RoundingMode.HALF_EVEN)
                .longValueExact();
    }
}
