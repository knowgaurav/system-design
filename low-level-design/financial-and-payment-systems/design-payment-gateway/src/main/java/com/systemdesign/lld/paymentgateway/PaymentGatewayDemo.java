package com.systemdesign.lld.paymentgateway;

import com.systemdesign.lld.paymentgateway.strategy.PaymentProcessors;

public final class PaymentGatewayDemo {
    public static void main(String[] args) throws Exception {
        var gateway = new PaymentGatewayService(new PaymentProcessors());
        gateway.observe(System.out::println);
        gateway.pay("order", "demo", 1000);
        gateway.refund("order", "first", 150);
        gateway.refund("order");
        gateway.dispatch();
    }
}
