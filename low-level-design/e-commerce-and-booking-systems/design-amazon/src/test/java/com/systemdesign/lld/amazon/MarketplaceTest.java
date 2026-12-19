package com.systemdesign.lld.amazon;

import com.systemdesign.lld.amazon.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.amazon.enums.OrderStatus;
import com.systemdesign.lld.amazon.enums.ProductCategory;
import com.systemdesign.lld.amazon.models.Account;
import com.systemdesign.lld.amazon.models.Address;
import com.systemdesign.lld.amazon.models.CartItem;
import com.systemdesign.lld.amazon.models.Customer;
import com.systemdesign.lld.amazon.models.Order;
import com.systemdesign.lld.amazon.models.OrderLineItem;
import com.systemdesign.lld.amazon.models.Product;
import com.systemdesign.lld.amazon.models.ShoppingCart;
import com.systemdesign.lld.amazon.services.InventoryService;
import com.systemdesign.lld.amazon.services.OrderService;
import com.systemdesign.lld.amazon.services.PaymentService;
import com.systemdesign.lld.amazon.services.SearchService;
import com.systemdesign.lld.amazon.strategies.CreditCardPaymentStrategy;
import com.systemdesign.lld.amazon.strategies.UPIPaymentStrategy;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class MarketplaceTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("checkoutAndCancellation", MarketplaceTest::checkoutAndCancellation);
        run("shipping", MarketplaceTest::shipping);
        run("historyOwnership", MarketplaceTest::historyOwnership);
        run("reviewAndGift", MarketplaceTest::reviewAndGift);
        run("restoreStock", MarketplaceTest::restoreStock);
        run("lastUnit", ConcurrencyDemo::lastUnit);
        run("fulfillment", MarketplaceTest::fulfillment);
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

    private static void checkoutAndCancellation() {
        var store = new OnlineShoppingSystem();
        store.list("tea", 250, 2);
        assertThrows(
                IllegalArgumentException.class,
                () -> store.checkout("A", Map.of("tea", 2, "milk", 1)));
        var order = store.checkout("B", Map.of("tea", 2));
        if (!(order.total() == 500 && store.search("tea").isEmpty())) {
            throw new AssertionError("order.total()==500&&store.search(\"tea\").isEmpty()");
        }
        store.update(order.id(), Order.Status.CANCELLED);
        if (!(store.search("tea").size() == 1)) {
            throw new AssertionError("store.search(\"tea\").size()==1");
        }
        assertThrows(
                IllegalStateException.class,
                () -> store.update(order.id(), Order.Status.CANCELLED));
    }

    private static void shipping() {
        var store = new OnlineShoppingSystem();
        store.list("book", 550, 1);
        var order = store.checkout("A", Map.of("book", 1));
        store.update(order.id(), Order.Status.SHIPPED);
        assertThrows(
                IllegalStateException.class,
                () -> store.update(order.id(), Order.Status.CANCELLED));
        store.update(order.id(), Order.Status.DELIVERED);
        if (!(store.history("A").getFirst().status() == Order.Status.DELIVERED)) {
            throw new AssertionError(
                    "store.history(\"A\").getFirst().status()==Order.Status.DELIVERED");
        }
    }

    private static void historyOwnership() {
        var store = new OnlineShoppingSystem();
        store.list("pen", 25, 3);
        var basket = new HashMap<String, Integer>();
        basket.put("pen", 2);
        var order = store.checkout("A", basket);
        basket.clear();
        if (!(order.items().get("pen") == 2 && store.history("B").isEmpty())) {
            throw new AssertionError(
                    "order.items().get(\"pen\")==2&&store.history(\"B\").isEmpty()");
        }
        assertThrows(IllegalArgumentException.class, () -> store.checkout("B", Map.of("pen", 2)));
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

    private static void reviewAndGift() {
        var m = new OnlineShoppingSystem();
        m.list("A", 100, 2);
        var o = m.purchase("P", Map.of("A", 1), true, p -> true);
        check(o.total() == 250, "o.total()==250");
        assertThrows(IllegalArgumentException.class, () -> m.review("P", "A", 5, "premature"));
        m.update(o.id(), Order.Status.SHIPPED);
        m.update(o.id(), Order.Status.DELIVERED);
        m.review("P", "A", 5, "Good");
        check(m.rating("A") == 5, "m.rating(\"A\")==5");
    }

    private static void restoreStock() {
        var m = new OnlineShoppingSystem();
        m.list("A", 50, 1);
        m.wish("P", "A");
        assertThrows(
                IllegalStateException.class,
                () -> m.purchase("P", Map.of("A", 1), false, p -> false));
        check(
                m.search("A").size() == 1 && m.wishlist("P").contains("A"),
                "m.search(\"A\").size()==1&&m.wishlist(\"P\").contains(\"A\")");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void fulfillment() {
        var shop = new OnlineShoppingSystem();
        var buyer = new Customer("Lee", new Address("Oak", "York", "12"));
        var book = new Product("book", 100, ProductCategory.BOOKS);
        new InventoryService(shop).stock(book, 2);
        check(
                new SearchService(shop).search("book", 1).equals(List.of(book.sku())),
                "new SearchService(shop).search(\"book\",1).equals(List.of(book.sku()))");
        var cart = new ShoppingCart();
        cart.add(new CartItem(book, 2));
        var order =
                new PaymentService(new UPIPaymentStrategy(new Account(200)))
                        .pay(cart, shop, buyer.name());
        check(
                order.orderStatus() == OrderStatus.PLACED
                        && order.total() == new OrderLineItem(book.sku(), book.price(), 2).total(),
                "order.orderStatus()==OrderStatus.PLACED&&order.total()==new"
                    + " OrderLineItem(book.sku(),book.price(),2).total()");
        var orders = new OrderService(shop);
        orders.ship(order.id());
        check(
                orders.deliver(order.id()).orderStatus() == OrderStatus.DELIVERED,
                "orders.deliver(order.id()).orderStatus()==OrderStatus.DELIVERED");
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        shop.purchase(
                                "Next",
                                Map.of("book", 1),
                                false,
                                new CreditCardPaymentStrategy(n -> true)));
    }
}
