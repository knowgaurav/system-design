package com.systemdesign.lld.restaurant;

import com.systemdesign.lld.restaurant.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.restaurant.decorators.TaxDecorator;
import com.systemdesign.lld.restaurant.enums.TableStatus;
import com.systemdesign.lld.restaurant.extensions.Discount;
import com.systemdesign.lld.restaurant.extensions.Dish;
import com.systemdesign.lld.restaurant.models.BaseBill;
import com.systemdesign.lld.restaurant.models.Chef;
import com.systemdesign.lld.restaurant.models.Menu;
import com.systemdesign.lld.restaurant.models.MenuItem;
import com.systemdesign.lld.restaurant.models.Order;
import com.systemdesign.lld.restaurant.models.OrderItem;
import com.systemdesign.lld.restaurant.models.Restaurant;
import com.systemdesign.lld.restaurant.models.Table;
import com.systemdesign.lld.restaurant.models.Waiter;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class RestaurantTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("serviceAndBill", RestaurantTest::serviceAndBill);
        run("noDoubleSeating", RestaurantTest::noDoubleSeating);
        run("kitchenOrder", RestaurantTest::kitchenOrder);
        run("calendar", RestaurantTest::calendar);
        run("inventoryAndBill", RestaurantTest::inventoryAndBill);
        run("competingHosts", ConcurrencyDemo::competingHosts);
        run("tableToBill", RestaurantTest::tableToBill);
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

    private static void serviceAndBill() {
        var restaurant = new Restaurant(Map.of(1, 4, 2, 2));
        int table = restaurant.seat(2);
        if (!(table == 2)) {
            throw new AssertionError("table==2");
        }
        restaurant.order(table, new Dish("Soup", 250));
        assertThrows(IllegalStateException.class, () -> restaurant.checkout(table));
        restaurant.serve(table);
        if (!(restaurant.checkout(table).total() == 250)) {
            throw new AssertionError("restaurant.checkout(table).total()==250");
        }
        if (!(restaurant.seat(2) == table)) {
            throw new AssertionError("restaurant.seat(2)==table");
        }
    }

    private static void noDoubleSeating() {
        var restaurant = new Restaurant(Map.of(1, 2));
        restaurant.seat(2);
        assertThrows(IllegalStateException.class, () -> restaurant.seat(1));
        assertThrows(IllegalArgumentException.class, () -> restaurant.checkout(2));
    }

    private static void kitchenOrder() {
        var restaurant = new Restaurant(Map.of(1, 4));
        int table = restaurant.seat(3);
        var starter = new Dish("Soup", 100);
        restaurant.order(table, starter);
        restaurant.order(table, new Dish("Rice", 300));
        if (!(restaurant.serve(table).equals(starter))) {
            throw new AssertionError("restaurant.serve(table).equals(starter)");
        }
        restaurant.serve(table);
        if (!(restaurant.checkout(table).total() == 400)) {
            throw new AssertionError("restaurant.checkout(table).total()==400");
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

    private static void calendar() {
        var r = new RestaurantManagementSystemFacade(Map.of(1, 4), Discount.NONE);
        r.book("A", 1, Instant.EPOCH, Instant.MAX);
        assertThrows(IllegalStateException.class, () -> r.book("B", 1, Instant.EPOCH, Instant.MAX));
    }

    private static void inventoryAndBill() {
        var r = new RestaurantManagementSystemFacade(Map.of(1, 4), Discount.LOYALTY);
        r.arrive(r.book("A", 1, Instant.EPOCH, Instant.MAX), Instant.EPOCH);
        var dish = new Dish("Pie", 101);
        r.menu(dish, Map.of("milk", 1));
        r.supply("milk", 1);
        r.order(1, dish);
        assertThrows(IllegalStateException.class, () -> r.order(1, dish));
        r.serve(1);
        check(
                r.split(1, 100, 2).equals(List.of(46L, 45L)),
                "r.split(1,100,2).equals(List.of(46L,45L))");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void tableToBill() {
        var table = new Table(2, 4, TableStatus.FREE);
        check(table.fits(4) && !table.fits(5), "table.fits(4)&&!table.fits(5)");
        var menu = new Menu(List.of(new MenuItem(new Dish("Soup", 200), "Starter")));
        var item = new OrderItem(menu.category("Starter").getFirst());
        var order = new Order(table.number(), List.of(item));
        assertThrows(IllegalStateException.class, () -> order.bill());
        var chef = new Chef("Lee");
        chef.prepare(item);
        chef.ready(item);
        new Waiter("Sam").serve(item);
        check(
                new TaxDecorator(new BaseBill(order.bill())).total() == 210,
                "new TaxDecorator(new BaseBill(order.bill())).total()==210");
    }
}
