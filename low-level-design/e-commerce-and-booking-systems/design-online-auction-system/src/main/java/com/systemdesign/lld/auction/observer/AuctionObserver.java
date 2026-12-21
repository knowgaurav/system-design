package com.systemdesign.lld.auction.observer;

import com.systemdesign.lld.auction.models.Bid;

@FunctionalInterface
public interface AuctionObserver {
    void onEvent(Bid event);
}
