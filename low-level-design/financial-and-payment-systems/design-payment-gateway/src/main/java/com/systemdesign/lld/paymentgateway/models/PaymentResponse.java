package com.systemdesign.lld.paymentgateway.models;

public record PaymentResponse(String key, long cents, Status status) {
    public enum Status {
        PAID,
        DECLINED,
        REFUNDED
    }
}
