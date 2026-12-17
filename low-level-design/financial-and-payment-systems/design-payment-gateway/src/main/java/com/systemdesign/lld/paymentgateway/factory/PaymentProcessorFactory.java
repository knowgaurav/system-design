package com.systemdesign.lld.paymentgateway;

class PaymentProcessorFactory {
    public static PaymentProcessor getProcessor(PaymentMethod method) {
        return switch (method) {
            case CREDIT_CARD -> new CreditCardProcessor();
            case UPI -> new UPIProcessor();
            case PAYPAL -> new PayPalProcessor();

            default -> throw new IllegalArgumentException("Unsupported payment method: " + method);
        };
    }
}
