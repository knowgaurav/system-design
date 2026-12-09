package com.systemdesign.lld.atm;

import java.util.*;
import java.util.concurrent.*;

public class AtmTest {
    public static void main(String[] args) throws Exception {
        if (!AtmTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var cash = new CashDispenser();
        cash.addCash(Denomination.HUNDRED, 1);
        cash.addCash(Denomination.TWENTY, 2);
        assert !cash.canDispense(30);
        assert cash.getTotalCash() == 140;
        assert cash.dispense(120).get(Denomination.TWENTY) == 1;
        assert cash.getTotalCash() == 20;
        var account = new Account("shared", 100);
        var winners = new java.util.concurrent.atomic.AtomicInteger();
        race(2, () -> {
            try {
                account.debit(80);
                winners.incrementAndGet();
            } catch (ATMException insufficientFunds) {
                // One debit must fail.
            }
        });
        assert winners.get() == 1 && account.getBalance() == 20;
        System.out.println("Passed — Cash allocation and competing debits");
    }

    private static void race(int size, Runnable action) throws Exception {
        var ready = new CountDownLatch(size);
        var start = new CountDownLatch(1);
        try (var workers = Executors.newVirtualThreadPerTaskExecutor()) {
            var results = new ArrayList<Future<?>>();
            for (int i = 0; i < size; i++) {
                results.add(workers.submit(() -> {
                    ready.countDown();
                    start.await(10, TimeUnit.SECONDS);
                    action.run();
                    return null;
                }));
            }
            if (!ready.await(5, TimeUnit.SECONDS)) throw new AssertionError("Workers unavailable");
            start.countDown();
            for (var result : results) result.get(10, TimeUnit.SECONDS);
        }
    }
}
