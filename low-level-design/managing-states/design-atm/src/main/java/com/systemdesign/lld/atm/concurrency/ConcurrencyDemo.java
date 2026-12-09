package com.systemdesign.lld.atm.concurrency;

import com.systemdesign.lld.atm.core.ATM;
import com.systemdesign.lld.atm.core.BankService;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntConsumer;

public final class ConcurrencyDemo {
    public static void main(String[] args) {
        sharedFunds();
        System.out.println("Verified sharedFunds");
    }

    public static void sharedFunds() {
        var bank = new BankService((card, pin) -> true);
        var account = bank.open("A", 100);
        var wins = new AtomicInteger();
        race(
                16,
                i -> {
                    var atm = new ATM(bank, 20, 10);
                    atm.insert("A");
                    atm.verify("ok");
                    try {
                        atm.fastCash(100);
                        wins.incrementAndGet();
                    } catch (IllegalStateException declined) {
                    }
                });
        check(wins.get() == 1 && account.balance() == 0, "wins.get()==1&&account.balance()==0");
    }

    private static void race(int workers, IntConsumer action) {
        var start = new CountDownLatch(1);
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<Void>> jobs = new ArrayList<>();
            for (int i = 0; i < workers; i++) {
                int id = i;
                jobs.add(
                        pool.submit(
                                () -> {
                                    start.await();
                                    action.accept(id);
                                    return null;
                                }));
            }
            start.countDown();
            for (var job : jobs) {
                job.get(10, TimeUnit.SECONDS);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError(e);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
