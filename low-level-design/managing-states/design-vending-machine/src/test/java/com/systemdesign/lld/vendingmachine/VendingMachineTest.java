package com.systemdesign.lld.vendingmachine;

import com.systemdesign.lld.vendingmachine.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.vendingmachine.extensions.Purchase;

import java.util.List;
import java.util.Map;

public final class VendingMachineTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("changeAndStock", VendingMachineTest::changeAndStock);
        run("refundOnce", VendingMachineTest::refundOnce);
        run("selectionIsExclusive", VendingMachineTest::selectionIsExclusive);
        run("limitedDrawer", VendingMachineTest::limitedDrawer);
        run("cardDecline", VendingMachineTest::cardDecline);
        run("concurrentSale", ConcurrencyDemo::concurrentSale);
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

    private static void changeAndStock() {
        var machine = new VendingMachine();
        machine.stock("Tea", 75, 1);
        machine.select("Tea");
        machine.insert(50);
        assertThrows(IllegalStateException.class, () -> machine.dispense());
        machine.insert(50);
        if (!(machine.dispense().equals(new Purchase("Tea", 25)))) {
            throw new AssertionError("machine.dispense().equals(new Purchase(\"Tea\",25))");
        }
        assertThrows(IllegalStateException.class, () -> machine.select("Tea"));
    }

    private static void refundOnce() {
        var machine = new VendingMachine();
        assertThrows(IllegalStateException.class, () -> machine.insert(10));
        machine.stock("Bar", 30, 1);
        machine.select("Bar");
        machine.insert(20);
        if (!(machine.cancel() == 20 && machine.cancel() == 0)) {
            throw new AssertionError("machine.cancel()==20&&machine.cancel()==0");
        }
        if (!(machine.select("Bar") == 30)) {
            throw new AssertionError("machine.select(\"Bar\")==30");
        }
    }

    private static void selectionIsExclusive() {
        var machine = new VendingMachine();
        machine.stock("Juice", 80, 2);
        machine.stock("Pie", 150, 1);
        machine.select("Juice");
        machine.insert(80);
        assertThrows(IllegalStateException.class, () -> machine.select("Pie"));
        if (!(machine.dispense().equals(new Purchase("Juice", 0)))) {
            throw new AssertionError("machine.dispense().equals(new Purchase(\"Juice\",0))");
        }
        assertThrows(IllegalStateException.class, () -> machine.dispense());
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

    private static void limitedDrawer() {
        var m = new VendingMachine();
        m.stock("Bar", 4, 1);
        m.select("Bar");
        m.insert(10);
        m.loadCoins(4, 1);
        assertThrows(IllegalStateException.class, () -> m.dispenseCoins());
        m.loadCoins(3, 2);
        check(m.dispenseCoins().equals(Map.of(3, 2)), "m.dispenseCoins().equals(Map.of(3,2))");
    }

    private static void cardDecline() {
        var m = new VendingMachine();
        m.stock("Bar", 4, 1);
        m.select("Bar");
        assertThrows(IllegalStateException.class, () -> m.payByCard(n -> false));
        m.payByCard(n -> true);
        check(m.drainAlerts().equals(List.of("Bar")), "m.drainAlerts().equals(List.of(\"Bar\"))");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
