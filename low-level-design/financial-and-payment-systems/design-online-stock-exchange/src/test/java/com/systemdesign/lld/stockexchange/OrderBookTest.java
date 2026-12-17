package com.systemdesign.lld.stockexchange;

import com.systemdesign.lld.stockexchange.builder.OrderBuilder;
import com.systemdesign.lld.stockexchange.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.stockexchange.enums.OrderStatus;
import com.systemdesign.lld.stockexchange.enums.TransactionType;
import com.systemdesign.lld.stockexchange.models.Account;
import com.systemdesign.lld.stockexchange.models.OrderBook;
import com.systemdesign.lld.stockexchange.models.Stock;
import com.systemdesign.lld.stockexchange.models.Trade;
import com.systemdesign.lld.stockexchange.models.User;
import com.systemdesign.lld.stockexchange.states.OpenState;
import com.systemdesign.lld.stockexchange.states.PartiallyFilledState;

import java.util.List;

public final class OrderBookTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("priceTimeAndPartialFill", OrderBookTest::priceTimeAndPartialFill);
        run("uncrossedOrders", OrderBookTest::uncrossedOrders);
        run("buyPriority", OrderBookTest::buyPriority);
        run("stopLimit", OrderBookTest::stopLimit);
        run("cashLimit", OrderBookTest::cashLimit);
        run("oversell", ConcurrencyDemo::oversell);
        run("symbolIsolation", OrderBookTest::symbolIsolation);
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

    private static void priceTimeAndPartialFill() {
        var book = new OrderBook();
        book.submit(TransactionType.SELL, 101, 5);
        book.submit(TransactionType.SELL, 100, 2);
        book.submit(TransactionType.SELL, 100, 5);
        var fill = book.submit(TransactionType.BUY, 103, 4);
        if (!(fill.trades().equals(List.of(new Trade(4, 2, 100, 2), new Trade(4, 3, 100, 2))))) {
            throw new AssertionError(
                    "fill.trades().equals(List.of(new Trade(4,2,100,2),new Trade(4,3,100,2)))");
        }
        if (!(book.cancel(3) && !book.cancel(2))) {
            throw new AssertionError("book.cancel(3)&&!book.cancel(2)");
        }
    }

    private static void uncrossedOrders() {
        var book = new OrderBook();
        book.submit(TransactionType.BUY, 80, 1);
        if (!(book.submit(TransactionType.SELL, 81, 2).trades().isEmpty())) {
            throw new AssertionError("book.submit(TransactionType.SELL,81,2).trades().isEmpty()");
        }
        var fill = book.submit(TransactionType.SELL, 79, 3);
        if (!(fill.remaining() == 2 && fill.trades().getFirst().price() == 80)) {
            throw new AssertionError("fill.remaining()==2&&fill.trades().getFirst().price()==80");
        }
    }

    private static void buyPriority() {
        var book = new OrderBook();
        book.submit(TransactionType.BUY, 110, 3);
        book.submit(TransactionType.BUY, 110, 4);
        if (!(book.submit(TransactionType.SELL, 100, 1).trades().getFirst().buyId() == 1)) {
            throw new AssertionError(
                    "book.submit(TransactionType.SELL,100,1).trades().getFirst().buyId()==1");
        }
        if (!(book.submit(TransactionType.SELL, 105, 2).trades().getFirst().buyId() == 1)) {
            throw new AssertionError(
                    "book.submit(TransactionType.SELL,105,2).trades().getFirst().buyId()==1");
        }
        assertThrows(IllegalArgumentException.class, () -> book.submit(TransactionType.SELL, 0, 1));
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

    private static void stopLimit() {
        var b = new StockBrokerageSystem();
        var a = b.open("A", 1000);
        b.quote("X", 100);
        b.place(new OrderBuilder("A", "X").buy(2).build());
        long id = b.place(new OrderBuilder("A", "X").sell(1).stop(90).limit(87).build());
        b.quote("X", 80);
        check(a.units("X") == 2, "a.units(\"X\")==2");
        b.quote("X", 95);
        check(a.realized() == -5 && !b.cancel(id), "a.realized()==-5&&!b.cancel(id)");
    }

    private static void cashLimit() {
        var b = new StockBrokerageSystem();
        b.open("A", 10);
        b.quote("X", 100);
        assertThrows(
                IllegalArgumentException.class,
                () -> b.place(new OrderBuilder("A", "X").buy(1).build()));
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void symbolIsolation() {
        var exchange = new StockExchange();
        var stock = new Stock("ABC", 50);
        var investor = new User("Ria", new Account(150));
        var book = exchange.book(stock.symbol());
        book.submit(TransactionType.SELL, stock.price(), 2);
        check(
                exchange.book("XYZ").submit(TransactionType.BUY, 50, 3).status()
                        == OrderStatus.OPEN,
                "exchange.book(\"XYZ\").submit(TransactionType.BUY,50,3).status()==OrderStatus.OPEN");
        var result = exchange.book("ABC").submit(TransactionType.BUY, 50, 3);
        check(
                result.status() == OrderStatus.PARTIALLY_FILLED
                        && new OpenState().allows(new PartiallyFilledState()),
                "result.status()==OrderStatus.PARTIALLY_FILLED&&new OpenState().allows(new"
                    + " PartiallyFilledState())");
        for (var trade : result.trades()) {
            investor.account()
                    .fill(TransactionType.BUY, trade.quantity(), trade.price(), stock.symbol());
        }
        check(
                investor.account().cash() == 50 && investor.account().units("ABC") == 2,
                "investor.account().cash()==50&&investor.account().units(\"ABC\")==2");
    }
}
