package com.systemdesign.lld.auction;

import com.systemdesign.lld.auction.models.Auction;

import java.time.Instant;

public final class AuctionSystemDemo {
    public static void main(String[] args) throws Exception {
        var sale = new Auction("M", 50, Instant.MAX);
        sale.observe(System.out::println);
        sale.proxy("A", 200, Instant.EPOCH);
        sale.proxy("B", 100, Instant.EPOCH);
    }
}
