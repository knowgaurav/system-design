package com.systemdesign.lld.paymentgateway;

import com.systemdesign.lld.paymentgateway.models.PaymentResponse;
import com.systemdesign.lld.paymentgateway.models.Transaction;
import com.systemdesign.lld.paymentgateway.observers.PaymentObserver;
import com.systemdesign.lld.paymentgateway.strategy.PaymentProcessor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;

/** A payment key identifies one charge and at most one full refund. */
public final class PaymentGatewayService {
    private record Request(String token, long cents) {}

    private final PaymentProcessor processor;
    private final Map<String, Request> requests = new HashMap<>();
    private final Map<String, PaymentResponse> payments = new HashMap<>();

    public PaymentGatewayService(PaymentProcessor processor) {
        this.processor = Objects.requireNonNull(processor);
    }

    public synchronized PaymentResponse pay(String key, String token, long cents) {
        if (key.isBlank() || token.isBlank() || cents <= 0) {
            throw new IllegalArgumentException("Invalid payment");
        }
        var request = new Request(token, cents);
        var prior = requests.putIfAbsent(key, request);
        if (prior != null && !prior.equals(request)) {
            throw new IllegalArgumentException("Key reused for another request");
        }
        if (payments.containsKey(key)) {
            return payments.get(key);
        }
        boolean charged = processor.charge(key, token, cents);
        PaymentResponse payment =
                new PaymentResponse(
                        key,
                        cents,
                        charged ? PaymentResponse.Status.PAID : PaymentResponse.Status.DECLINED);
        payments.put(key, payment);
        events.add(new Transaction(key, cents, payment.status().name()));
        return payment;
    }

    public synchronized PaymentResponse refund(String key) {
        var payment = payments.get(key);
        if (payment == null || payment.status() == PaymentResponse.Status.DECLINED) {
            throw new IllegalStateException("No successful payment");
        }
        if (payment.status() == PaymentResponse.Status.REFUNDED) {
            return payment;
        }
        long outstanding = payment.cents() - returned.getOrDefault(key, 0L);
        if (!processor.refund(key, outstanding)) {
            throw new IllegalStateException("Refund failed");
        }
        var refunded = new PaymentResponse(key, payment.cents(), PaymentResponse.Status.REFUNDED);
        returned.put(key, payment.cents());
        payments.put(key, refunded);
        events.add(new Transaction(key, outstanding, "REFUNDED"));
        return refunded;
    }

    private final Map<String, Long> returned = new HashMap<>();
    private final Map<String, Transaction> refunds = new HashMap<>();
    private final Queue<Transaction> events = new ConcurrentLinkedQueue<>();
    private final List<PaymentObserver> listeners = new CopyOnWriteArrayList<>();

    public void observe(PaymentObserver listener) {
        listeners.add(listener);
    }

    public void dispatch() {
        for (Transaction t; (t = events.poll()) != null; ) {
            for (var o : listeners) {
                o.onEvent(t);
            }
        }
    }

    public synchronized long refund(String key, String refundId, long amount) {
        var request = new Transaction(key, amount, "PARTIAL");
        if (refundId.isBlank() || amount <= 0) {
            throw new IllegalArgumentException();
        }
        if (refunds.containsKey(refundId)) {
            if (!refunds.get(refundId).equals(request)) {
                throw new IllegalArgumentException("Key conflict");
            }
            return returned.get(key);
        }
        PaymentResponse p = payments.get(key);
        long prior = returned.getOrDefault(key, 0L);
        if (p == null || p.status() != PaymentResponse.Status.PAID || amount > p.cents() - prior) {
            throw new IllegalStateException("Refund exceeds charge");
        }
        if (!processor.refund(key, amount)) {
            throw new IllegalStateException("Not refunded");
        }
        refunds.put(refundId, request);
        returned.put(key, prior + amount);
        if (prior + amount == p.cents()) {
            payments.put(key, new PaymentResponse(key, p.cents(), PaymentResponse.Status.REFUNDED));
        }
        events.add(request);
        return prior + amount;
    }
}
