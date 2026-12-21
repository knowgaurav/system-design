package com.systemdesign.lld.auction;

interface AuctionObserver {
    void onUpdate(Auction auction, String message);
}
