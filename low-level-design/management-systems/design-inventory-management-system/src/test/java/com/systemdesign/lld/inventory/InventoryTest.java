package com.systemdesign.lld.inventory;

import com.systemdesign.lld.inventory.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.inventory.enums.Category;
import com.systemdesign.lld.inventory.extensions.Sourcing;
import com.systemdesign.lld.inventory.models.Product;

import java.util.List;

public final class InventoryTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("reserveAndShip", InventoryTest::reserveAndShip);
        run("release", InventoryTest::release);
        run("independentReservations", InventoryTest::independentReservations);
        run("sourcing", InventoryTest::sourcing);
        run("failedTransfer", InventoryTest::failedTransfer);
        run("competingTransfers", ConcurrencyDemo::competingTransfers);
        run("productMovement", InventoryTest::productMovement);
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

    private static void reserveAndShip() {
        var inventory = new Warehouse();
        inventory.receive("tea", 10);
        var hold = inventory.reserve("tea", 8);
        assertThrows(IllegalStateException.class, () -> inventory.reserve("tea", 3));
        inventory.ship(hold.id());
        if (!(inventory.available("tea") == 2)) {
            throw new AssertionError("inventory.available(\"tea\")==2");
        }
        assertThrows(IllegalArgumentException.class, () -> inventory.cancel(hold.id()));
    }

    private static void release() {
        var inventory = new Warehouse();
        inventory.receive("tea", 4);
        var hold = inventory.reserve("tea", 4);
        if (!(inventory.lowStock(0).equals(List.of("tea")))) {
            throw new AssertionError("inventory.lowStock(0).equals(List.of(\"tea\"))");
        }
        inventory.cancel(hold.id());
        if (!(inventory.available("tea") == 4)) {
            throw new AssertionError("inventory.available(\"tea\")==4");
        }
    }

    private static void independentReservations() {
        var inventory = new Warehouse();
        inventory.receive("rice", 7);
        var first = inventory.reserve("rice", 2);
        var second = inventory.reserve("rice", 4);
        inventory.cancel(second.id());
        inventory.ship(first.id());
        if (!(inventory.available("rice") == 5)) {
            throw new AssertionError("inventory.available(\"rice\")==5");
        }
        assertThrows(IllegalArgumentException.class, () -> inventory.ship(first.id()));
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

    private static void sourcing() {
        var net = new InventoryManagementSystem(5, 20, Sourcing.MOST_STOCK);
        net.receive("A", "p", 6);
        net.receive("B", "p", 10);
        check(
                net.transfer("C", "p", 7).equals("B") && net.count("C", "p") == 7,
                "net.transfer(\"C\",\"p\",7).equals(\"B\")&&net.count(\"C\",\"p\")==7");
        check(
                net.reorders().size() == 1 && net.history("p").size() == 5,
                "net.reorders().size()==1&&net.history(\"p\").size()==5");
    }

    private static void failedTransfer() {
        var net = new InventoryManagementSystem(5, 20, Sourcing.MOST_STOCK);
        net.receive("A", "p", 2);
        assertThrows(IllegalStateException.class, () -> net.transfer("B", "p", 3));
        check(net.count("A", "p") == 2, "net.count(\"A\",\"p\")==2");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void productMovement() {
        var net = new InventoryManagementSystem(5, 20, Sourcing.MOST_STOCK);
        var product = new Product("ABC", "Rice", Category.FOOD);
        net.receive("A", product.sku(), 10);
        net.transfer("B", product.sku(), 4);
        check(
                net.count("A", product.sku()) == 6 && net.count("B", product.sku()) == 4,
                "net.count(\"A\",product.sku())==6&&net.count(\"B\",product.sku())==4");
    }
}
