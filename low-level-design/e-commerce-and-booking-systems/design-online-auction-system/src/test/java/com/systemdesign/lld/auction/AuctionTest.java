package com.systemdesign.lld.auction;

import com.systemdesign.lld.auction.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.auction.models.Auction;
import com.systemdesign.lld.auction.models.Bid;
import com.systemdesign.lld.auction.models.User;

import java.time.Instant;
import java.util.ArrayList;

public final class AuctionTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("winningBid", AuctionTest::winningBid);
        run("belowReserve", AuctionTest::belowReserve);
        run("noBidders", AuctionTest::noBidders);
        run("proxyPrice", AuctionTest::proxyPrice);
        run("reserve", AuctionTest::reserve);
        run("competingBids", ConcurrencyDemo::competingBids);
        run("listingAndBids", AuctionTest::listingAndBids);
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

    private static void winningBid() {
        var start = Instant.EPOCH;
        var end = start.plusSeconds(10);
        var sale = new Auction("A", 100, end);
        sale.bid("B", 90, start);
        sale.bid("C", 120, start);
        assertThrows(IllegalArgumentException.class, () -> sale.bid("D", 120, start));
        assertThrows(IllegalStateException.class, () -> sale.bid("D", 130, end));
        if (!(sale.close(end).orElseThrow().bidder().equals("C"))) {
            throw new AssertionError("sale.close(end).orElseThrow().bidder().equals(\"C\")");
        }
    }

    private static void belowReserve() {
        var sale = new Auction("A", 100, Instant.EPOCH.plusSeconds(5));
        assertThrows(IllegalArgumentException.class, () -> sale.bid("A", 120, Instant.EPOCH));
        sale.bid("B", 60, Instant.EPOCH);
        assertThrows(IllegalStateException.class, () -> sale.close(Instant.EPOCH));
        if (!(sale.close(Instant.EPOCH.plusSeconds(6)).isEmpty())) {
            throw new AssertionError("sale.close(Instant.EPOCH.plusSeconds(6)).isEmpty()");
        }
    }

    private static void noBidders() {
        var auction = new Auction("M", 200, Instant.EPOCH);
        if (!(auction.close(Instant.EPOCH).isEmpty())) {
            throw new AssertionError("auction.close(Instant.EPOCH).isEmpty()");
        }
        assertThrows(
                IllegalStateException.class,
                () -> auction.bid("B", 300, Instant.EPOCH.minusSeconds(1)));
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

    private static void proxyPrice() {
        var a = new Auction("S", 50, Instant.MAX);
        a.proxy("A", 100, Instant.EPOCH);
        var best = a.proxy("B", 75, Instant.EPOCH);
        check(
                best.amount() == 76 && best.bidder().equals("A"),
                "best.amount()==76&&best.bidder().equals(\"A\")");
    }

    private static void reserve() {
        var a = new Auction("S", 100, Instant.MAX);
        a.proxy("B", 90, Instant.EPOCH);
        check(a.close(Instant.MAX).isEmpty(), "a.close(Instant.MAX).isEmpty()");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void listingAndBids() {
        var service = new AuctionService();
        var sale = service.list("desk", new User("seller"), 10, Instant.MAX);
        var bid = service.offer("desk", new User("A"), 25, Instant.EPOCH);
        check(
                sale.close(Instant.MAX).orElseThrow().equals(bid),
                "sale.close(Instant.MAX).orElseThrow().equals(bid)");
        var manual = service.list("hat", new User("seller"), 2, Instant.MAX);
        var bids = new ArrayList<Bid>();
        manual.observe(bids::add);
        manual.bid("B", 3, Instant.EPOCH);
        check(
                bids.equals(manual.history()) && bids.size() == 1,
                "bids.equals(manual.history())&&bids.size()==1");
    }
}
