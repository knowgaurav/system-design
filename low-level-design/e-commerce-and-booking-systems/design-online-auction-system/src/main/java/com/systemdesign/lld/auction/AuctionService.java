package com.systemdesign.lld.auction;

import com.systemdesign.lld.auction.models.Auction;
import com.systemdesign.lld.auction.models.Bid;
import com.systemdesign.lld.auction.models.User;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class AuctionService {
    private final Map<String, Auction> listings = new ConcurrentHashMap<>();

    public Auction list(String lot, User seller, long reserve, Instant end) {
        var auction = new Auction(seller.name(), reserve, end);
        if (listings.putIfAbsent(lot, auction) != null) {
            throw new IllegalArgumentException("Duplicate lot");
        }
        return auction;
    }

    public Bid offer(String lot, User bidder, long ceiling, Instant now) {
        return Optional.ofNullable(listings.get(lot))
                .orElseThrow()
                .proxy(bidder.name(), ceiling, now);
    }
}
