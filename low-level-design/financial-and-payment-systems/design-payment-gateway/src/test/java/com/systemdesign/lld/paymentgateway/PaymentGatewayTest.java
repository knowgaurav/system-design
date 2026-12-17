package com.systemdesign.lld.paymentgateway;

import com.systemdesign.lld.paymentgateway.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.paymentgateway.enums.PaymentEnums;
import com.systemdesign.lld.paymentgateway.extensions.RetryingCheckout;
import com.systemdesign.lld.paymentgateway.factory.PaymentProcessorFactory;
import com.systemdesign.lld.paymentgateway.models.PaymentRequest;
import com.systemdesign.lld.paymentgateway.models.PaymentResponse;
import com.systemdesign.lld.paymentgateway.models.Transaction;
import com.systemdesign.lld.paymentgateway.strategy.PaymentProcessor;
import com.systemdesign.lld.paymentgateway.strategy.PaymentProcessors;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicInteger;

public final class PaymentGatewayTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("retrySafety", PaymentGatewayTest::retrySafety);
        run("declined", PaymentGatewayTest::declined);
        run("retryRefund", PaymentGatewayTest::retryRefund);
        run("refundLimits", PaymentGatewayTest::refundLimits);
        run("backoff", PaymentGatewayTest::backoff);
        run("refundRace", ConcurrencyDemo::refundRace);
        run("refundAuditTrail", PaymentGatewayTest::refundAuditTrail);
        System.out.printf("Results: %d passed, %d failed%n", passed, failed);
        if (failed != 0) {
            throw new AssertionError(failed + " test(s) failed");
        }
    }

    private static void run(String name, Runnable test) {
        try {
            test.run();
            passed++;
            System.out.println("  [PASS] " + name);
        } catch (AssertionError | RuntimeException failure) {
            failed++;
            System.err.println("  [FAIL] " + name);
            failure.printStackTrace();
        }
    }

    private static void retrySafety() {
        var calls = new AtomicInteger();
        var gateway =
                new PaymentGatewayService(
                        new PaymentProcessor() {
                            public boolean charge(String key, String token, long cents) {
                                calls.incrementAndGet();
                                return true;
                            }

                            public boolean refund(String key, long cents) {
                                calls.incrementAndGet();
                                return true;
                            }
                        });
        gateway.pay("a", "token", 100);
        gateway.pay("a", "token", 100);
        assertThrows(IllegalArgumentException.class, () -> gateway.pay("a", "token", 200));
        gateway.refund("a");
        gateway.refund("a");
        if (!(calls.get() == 2)) {
            throw new AssertionError("calls.get()==2");
        }
        if (!(gateway.pay("a", "token", 100).status() == PaymentResponse.Status.REFUNDED)) {
            throw new AssertionError(
                    "gateway.pay(\"a\",\"token\",100).status()==PaymentResponse.Status.REFUNDED");
        }
    }

    private static void declined() {
        var gateway =
                new PaymentGatewayService(
                        new PaymentProcessor() {
                            public boolean charge(String key, String token, long cents) {
                                return false;
                            }

                            public boolean refund(String key, long cents) {
                                throw new AssertionError();
                            }
                        });
        if (!(gateway.pay("b", "token", 50).status() == PaymentResponse.Status.DECLINED)) {
            throw new AssertionError(
                    "gateway.pay(\"b\",\"token\",50).status()==PaymentResponse.Status.DECLINED");
        }
        assertThrows(IllegalStateException.class, () -> gateway.refund("b"));
    }

    private static void retryRefund() {
        var attempts = new AtomicInteger();
        var gateway =
                new PaymentGatewayService(
                        new PaymentProcessor() {
                            public boolean charge(String key, String token, long cents) {
                                return true;
                            }

                            public boolean refund(String key, long cents) {
                                return attempts.incrementAndGet() == 2;
                            }
                        });
        gateway.pay("a", "token", 55);
        assertThrows(IllegalStateException.class, () -> gateway.refund("a"));
        if (!(gateway.refund("a").status() == PaymentResponse.Status.REFUNDED)) {
            throw new AssertionError(
                    "gateway.refund(\"a\").status()==PaymentResponse.Status.REFUNDED");
        }
    }

    private static void assertThrows(Class<? extends RuntimeException> type, Runnable operation) {
        try {
            operation.run();
        } catch (RuntimeException error) {
            if (type.isInstance(error)) {
                return;
            }
            throw new AssertionError("Expected " + type.getSimpleName(), error);
        }
        throw new AssertionError("Expected " + type.getSimpleName());
    }

    private static void refundLimits() {
        var g = new PaymentGatewayService(new PaymentProcessors());
        g.pay("x", "demo", 100);
        check(
                g.refund("x", "one", 70) == 70 && g.refund("x", "one", 70) == 70,
                "g.refund(\"x\",\"one\",70)==70&&g.refund(\"x\",\"one\",70)==70");
        assertThrows(IllegalStateException.class, () -> g.refund("x", "two", 31));
        check(
                g.refund("x").status() == PaymentResponse.Status.REFUNDED,
                "g.refund(\"x\").status()==PaymentResponse.Status.REFUNDED");
    }

    private static void backoff() {
        var calls = new AtomicInteger();
        var checkout =
                new RetryingCheckout(
                        new PaymentGatewayService(
                                new PaymentProcessors() {
                                    public boolean charge(String k, String t, long c) {
                                        if (calls.incrementAndGet() == 1) {
                                            throw new RetryingCheckout.TransientFailure();
                                        }
                                        return c == 120;
                                    }
                                }));
        var request = new PaymentRequest("1", "t", 100, "EUR", new BigDecimal("1.20"));
        check(
                checkout.submit(request, Instant.EPOCH).isEmpty()
                        && checkout.submit(request, Instant.EPOCH).isEmpty(),
                "checkout.submit(request,Instant.EPOCH).isEmpty()&&checkout.submit(request,Instant.EPOCH).isEmpty()");
        check(
                checkout.submit(request, Instant.EPOCH.plusSeconds(1)).orElseThrow().status()
                                == PaymentResponse.Status.PAID
                        && calls.get() == 2,
                "checkout.submit(request,Instant.EPOCH.plusSeconds(1)).orElseThrow().status()==PaymentResponse.Status.PAID&&calls.get()==2");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void refundAuditTrail() {
        var providers = new PaymentProcessorFactory();
        providers.register(PaymentEnums.CARD, new PaymentProcessors());
        var gateway = new PaymentGatewayService(providers.get(PaymentEnums.CARD));
        var log = new ArrayList<Transaction>();
        gateway.observe(log::add);
        gateway.pay("1", "token", 100);
        gateway.refund("1", "a", 30);
        gateway.refund("1");
        gateway.refund("1");
        gateway.dispatch();
        check(log.size() == 3, "log.size()==3");
        check(
                log.get(1).cents() == 30 && log.get(2).cents() == 70,
                "log.get(1).cents()==30&&log.get(2).cents()==70");
    }
}
