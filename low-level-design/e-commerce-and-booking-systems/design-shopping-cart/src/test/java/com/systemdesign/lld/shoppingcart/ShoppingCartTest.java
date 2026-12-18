package com.systemdesign.lld.shoppingcart;

import com.systemdesign.lld.shoppingcart.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.shoppingcart.enums.CartStatus;
import com.systemdesign.lld.shoppingcart.enums.DiscountType;
import com.systemdesign.lld.shoppingcart.enums.ProductCategory;
import com.systemdesign.lld.shoppingcart.models.Customer;
import com.systemdesign.lld.shoppingcart.models.Product;
import com.systemdesign.lld.shoppingcart.observers.AbandonedCartAlertObserver;
import com.systemdesign.lld.shoppingcart.observers.CartEventLogger;
import com.systemdesign.lld.shoppingcart.strategies.BuyXGetYFreeStrategy;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public final class ShoppingCartTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("quantityAndDiscount", ShoppingCartTest::quantityAndDiscount);
        run("priceIntegrity", ShoppingCartTest::priceIntegrity);
        run("immutableBasket", ShoppingCartTest::immutableBasket);
        run("savedItems", ShoppingCartTest::savedItems);
        run("expired", ShoppingCartTest::expired);
        run("cartRace", ConcurrencyDemo::cartRace);
        run("abandonedSession", ShoppingCartTest::abandonedSession);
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

    private static void quantityAndDiscount() {
        var cart = new Cart();
        var pen = new Product("pen", 75);
        cart.add(pen, 2);
        cart.add(pen, 2);
        if (!(cart.total(sum -> sum / 10) == 270)) {
            throw new AssertionError("cart.total(sum->sum/10)==270");
        }
        cart.update("pen", 0);
        if (!(cart.items().isEmpty())) {
            throw new AssertionError("cart.items().isEmpty()");
        }
    }

    private static void priceIntegrity() {
        var cart = new Cart();
        cart.add(new Product("tea", 100), 1);
        assertThrows(IllegalArgumentException.class, () -> cart.add(new Product("tea", 80), 2));
        assertThrows(IllegalArgumentException.class, () -> cart.total(sum -> 101));
        if (!(cart.subtotal() == 100)) {
            throw new AssertionError("cart.subtotal()==100");
        }
    }

    private static void immutableBasket() {
        var cart = new Cart();
        cart.add(new Product("Book", 400), 2);
        var before = cart.items();
        cart.update("Book", 1);
        if (!(before.getFirst().quantity() == 2 && cart.subtotal() == 400)) {
            throw new AssertionError("before.getFirst().quantity()==2&&cart.subtotal()==400");
        }
        assertThrows(UnsupportedOperationException.class, () -> before.clear());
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

    private static void savedItems() {
        var s = new ShoppingCartService(Instant.EPOCH, Duration.ofDays(1));
        s.add(new Product("x", 50), 3, Instant.EPOCH);
        s.save("x", Instant.EPOCH);
        check(s.wishlist().size() == 1, "s.wishlist().size()==1");
        s.restore("x", Instant.EPOCH);
        s.coupon("3", new BuyXGetYFreeStrategy(2, 1));
        check(
                s.checkout(List.of("3"), Instant.EPOCH) == 100,
                "s.checkout(List.of(\"3\"),Instant.EPOCH)==100");
    }

    private static void expired() {
        var s = new ShoppingCartService(Instant.EPOCH, Duration.ofSeconds(2));
        var n = new AtomicInteger();
        s.observe(status -> n.incrementAndGet());
        assertThrows(
                IllegalStateException.class,
                () -> s.checkout(List.of(), Instant.EPOCH.plusSeconds(2)));
        check(n.get() == 1, "n.get()==1");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void abandonedSession() {
        var buyer = new Customer("1", "Sam");
        var session = new ShoppingCartService(Instant.EPOCH, Duration.ofMinutes(5));
        var events = new ArrayList<CartStatus>();
        var alerts = new ArrayList<String>();
        session.observe(new CartEventLogger(events::add));
        session.observe(new AbandonedCartAlertObserver(status -> alerts.add(buyer.id())));
        session.add(new Product(ProductCategory.BOOKS.name(), 100), 1, Instant.EPOCH);
        session.coupon("ten", DiscountType.PERCENT, 10);
        session.status(Instant.MAX);
        session.status(Instant.MAX);
        check(
                alerts.equals(List.of("1")) && events.equals(List.of(CartStatus.ABANDONED)),
                "alerts.equals(List.of(\"1\"))&&events.equals(List.of(CartStatus.ABANDONED))");
    }
}
