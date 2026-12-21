package com.systemdesign.lld.auction;

import java.time.*;
import java.math.*;

public class AuctionTest {
    public static void main(String[] args) throws Exception {
        if (!AuctionTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var sale = new Auction("Item", "Test", BigDecimal.TEN, LocalDateTime.now().plusDays(1));
        var buyer = new User("Sam");
        sale.placeBid(buyer, BigDecimal.valueOf(12));
        sale.endAuction();
        assert sale.getWinningBid().getBidder() == buyer;
        System.out.println("Passed — Winning bid after explicit close");
    }
}
