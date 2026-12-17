package com.systemdesign.lld.splitwise;

import com.systemdesign.lld.splitwise.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.splitwise.entities.EqualSplit;
import com.systemdesign.lld.splitwise.entities.ExactSplit;
import com.systemdesign.lld.splitwise.entities.Expense;
import com.systemdesign.lld.splitwise.entities.Group;
import com.systemdesign.lld.splitwise.entities.PercentageSplit;
import com.systemdesign.lld.splitwise.entities.User;
import com.systemdesign.lld.splitwise.enums.SplitType;
import com.systemdesign.lld.splitwise.extensions.Transfer;
import com.systemdesign.lld.splitwise.observer.EmailNotificationObserver;
import com.systemdesign.lld.splitwise.strategy.PercentageSplitStrategy;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class SplitwiseTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("remainder", SplitwiseTest::remainder);
        run("netting", SplitwiseTest::netting);
        run("multiPartySettlement", SplitwiseTest::multiPartySettlement);
        run("percentageRounding", SplitwiseTest::percentageRounding);
        run("conversion", SplitwiseTest::conversion);
        run("recurringRace", ConcurrencyDemo::recurringRace);
        run("groupLedgerAndReceipts", SplitwiseTest::groupLedgerAndReceipts);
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

    private static void remainder() {
        var ledger = new BalanceSheet();
        ledger.split("A", 100, List.of("A", "B", "C"));
        if (!(ledger.balance("A") == 66 && ledger.balance("B") == -33)) {
            throw new AssertionError("ledger.balance(\"A\")==66&&ledger.balance(\"B\")==-33");
        }
        ledger.plan().forEach(ledger::settle);
        if (!(ledger.plan().isEmpty())) {
            throw new AssertionError("ledger.plan().isEmpty()");
        }
    }

    private static void netting() {
        var ledger = new BalanceSheet();
        ledger.expense("A", Map.of("B", 50L));
        ledger.expense("B", Map.of("C", 30L));
        if (!(ledger.balance("B") == -20)) {
            throw new AssertionError("ledger.balance(\"B\")==-20");
        }
        assertThrows(
                IllegalArgumentException.class, () -> ledger.settle(new Transfer("B", "A", 21)));
        assertThrows(IllegalArgumentException.class, () -> ledger.split("A", 5, List.of("B", "B")));
    }

    private static void multiPartySettlement() {
        var ledger = new BalanceSheet();
        ledger.expense("A", Map.of("B", 30L, "C", 40L));
        ledger.expense("D", Map.of("C", 25L));
        var plan = ledger.plan();
        if (!(ledger.balance("C") == -65)) {
            throw new AssertionError("ledger.balance(\"C\")==-65");
        }
        plan.forEach(ledger::settle);
        for (String name : List.of("A", "B", "C", "D")) {
            if (!(ledger.balance(name) == 0)) {
                throw new AssertionError("ledger.balance(name)==0");
            }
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

    private static void percentageRounding() {
        var shares = new PercentageSplitStrategy().shares(101, Map.of("A", 50L, "B", 50L));
        check(
                shares.get("A") == 51 && shares.get("B") == 50,
                "shares.get(\"A\")==51&&shares.get(\"B\")==50");
        assertThrows(
                IllegalArgumentException.class,
                () -> new PercentageSplitStrategy().shares(10, Map.of("A", 10L)));
    }

    private static void conversion() {
        var s = new BalanceSheet();
        s.convert("A", 101, new BigDecimal("1.5"), List.of("A", "B"));
        check(s.balance("B") == -76, "s.balance(\"B\")==-76");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void groupLedgerAndReceipts() {
        var service = new SplitwiseService();
        var user = new User("A");
        var group = new Group("Trip", Set.of(user.id(), "B"));
        var ledger = service.create(group);
        var messages = new ArrayList<Expense>();
        service.observe(new EmailNotificationObserver(messages::add));
        service.add(
                group,
                user.id(),
                100,
                List.of(new EqualSplit("A", 1), new EqualSplit("B", 1)),
                SplitType.EQUAL);
        service.add(
                group,
                "B",
                100,
                List.of(new PercentageSplit("A", 25), new PercentageSplit("B", 75)),
                SplitType.PERCENTAGE);
        service.add(group, "B", 25, List.of(new ExactSplit("A", 25)), SplitType.EXACT);
        check(
                ledger.plan().isEmpty() && messages.size() == 3,
                "ledger.plan().isEmpty()&&messages.size()==3");
    }
}
