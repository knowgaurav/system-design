package com.systemdesign.lld.splitwise.concurrency;

import com.systemdesign.lld.splitwise.BalanceSheet;
import com.systemdesign.lld.splitwise.entities.Expense;
import com.systemdesign.lld.splitwise.extensions.Recurring;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntConsumer;

public final class ConcurrencyDemo {
    public static void main(String[] args) {
        recurringRace();
        System.out.println("Verified recurringRace");
    }

    public static void recurringRace() {
        var ledger = new BalanceSheet();
        var plan = new Recurring(ledger, new Expense("A", Map.of("B", 150L)), LocalDate.EPOCH, 7);
        race(20, i -> plan.postThrough(LocalDate.EPOCH.plusDays(14)));
        check(ledger.balance("A") == 450, "ledger.balance(\"A\")==450");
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
