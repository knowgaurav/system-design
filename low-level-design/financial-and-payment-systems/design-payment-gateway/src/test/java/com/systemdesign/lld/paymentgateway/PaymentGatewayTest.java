package com.systemdesign.lld.paymentgateway;

import java.util.*;

public class PaymentGatewayTest {
    public static void main(String[] args) throws Exception {
        if (!PaymentGatewayTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        try {
            new PaymentRequest("k", "buyer", 0, "USD", PaymentMethod.CREDIT_CARD, Map.of());
            throw new AssertionError("Zero payment accepted");
        } catch (IllegalArgumentException expected) {
            assert expected.getMessage().contains("amount");
        }
        System.out.println("Passed — Reject a zero payment amount");
    }
}
