package com.systemdesign.lld.fooddelivery;

import com.systemdesign.lld.fooddelivery.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.fooddelivery.models.Address;
import com.systemdesign.lld.fooddelivery.models.Customer;
import com.systemdesign.lld.fooddelivery.models.Menu;
import com.systemdesign.lld.fooddelivery.models.MenuItem;
import com.systemdesign.lld.fooddelivery.models.Order;
import com.systemdesign.lld.fooddelivery.models.OrderItem;
import com.systemdesign.lld.fooddelivery.models.Restaurant;
import com.systemdesign.lld.fooddelivery.strategies.search.RestaurantSearchStrategy;

import java.util.List;
import java.util.Map;

public final class FoodDeliveryTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("tracking", FoodDeliveryTest::tracking);
        run("cancellation", FoodDeliveryTest::cancellation);
        run("courierExclusivity", FoodDeliveryTest::courierExclusivity);
        run("locationAndReview", FoodDeliveryTest::locationAndReview);
        run("cancelRestores", FoodDeliveryTest::cancelRestores);
        run("limitedStock", ConcurrencyDemo::limitedStock);
        run("searchToOrder", FoodDeliveryTest::searchToOrder);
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

    private static void tracking() {
        var service = new FoodDeliveryService();
        service.menu("Cafe", Map.of("Pie", 125));
        long id = service.place("A", "Cafe", Map.of("Pie", 2)).id();
        if (!(service.track(id).total() == 250)) {
            throw new AssertionError("service.track(id).total()==250");
        }
        service.advance(id, "Cafe");
        service.advance(id, "Cafe");
        service.advance(id, "R");
        assertThrows(IllegalArgumentException.class, () -> service.advance(id, "S"));
        if (!(service.advance(id, "R").stage() == Order.Stage.DELIVERED)) {
            throw new AssertionError("service.advance(id,\"R\").stage()==Order.Stage.DELIVERED");
        }
    }

    private static void cancellation() {
        var service = new FoodDeliveryService();
        service.menu("Cafe", Map.of("Pie", 125));
        assertThrows(
                IllegalArgumentException.class,
                () -> service.place("A", "Cafe", Map.of("Soup", 2)));
        long id = service.place("A", "Cafe", Map.of("Pie", 1)).id();
        service.cancel(id, "A");
        assertThrows(IllegalStateException.class, () -> service.advance(id, "Cafe"));
    }

    private static void courierExclusivity() {
        var service = new FoodDeliveryService();
        service.menu("Deli", Map.of("Soup", 250));
        for (int i = 0; i < 2; i++) {
            var order = service.place("A", "Deli", Map.of("Soup", 1));
            service.advance(order.id(), "Deli");
            service.advance(order.id(), "Deli");
        }
        service.advance(1, "R");
        assertThrows(IllegalStateException.class, () -> service.advance(2, "R"));
        service.advance(1, "R");
        if (!(service.advance(2, "R").stage() == Order.Stage.IN_TRANSIT)) {
            throw new AssertionError("service.advance(2,\"R\").stage()==Order.Stage.IN_TRANSIT");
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

    private static void locationAndReview() {
        var s = new FoodDeliveryService();
        s.menu("X", Map.of("a", 10));
        s.place("A", "X", Map.of("a", 1));
        for (String user : List.of("X", "X", "R")) {
            s.advance(1, user);
        }
        s.locate(1, "R", new Address(1, 2));
        s.advance(1, "R");
        s.review(1, "A", 4, "Warm");
        check(
                s.location(1).isPresent() && s.rating("X") == 4,
                "s.location(1).isPresent()&&s.rating(\"X\")==4");
        assertThrows(IllegalArgumentException.class, () -> s.review(1, "A", 5, "Again"));
    }

    private static void cancelRestores() {
        var s = new FoodDeliveryService();
        s.menu("X", Map.of("a", 10));
        s.supply("X", "a", 1);
        s.place("A", "X", Map.of("a", 1));
        s.cancel(1, "A");
        check(
                s.place("A", "X", Map.of("a", 1)).total() == 10,
                "s.place(\"A\",\"X\",Map.of(\"a\",1)).total()==10");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void searchToOrder() {
        var customer = new Customer("Ana", new Address(1, 1));
        var line = new OrderItem(new MenuItem("Soup", 200), 2);
        var shop = new Restaurant("Town Cafe", new Menu(List.of(line.item())), new Address(1, 1));
        check(
                RestaurantSearchStrategy.BY_NAME.matches(shop, "cafe"),
                "RestaurantSearchStrategy.BY_NAME.matches(shop,\"cafe\")");
        var service = new FoodDeliveryService();
        service.menu(shop.name(), shop.menu().prices());
        var order =
                service.place(
                        customer.name(), shop.name(), Map.of(line.item().name(), line.units()));
        check(order.total() == line.total(), "order.total()==line.total()");
    }
}
