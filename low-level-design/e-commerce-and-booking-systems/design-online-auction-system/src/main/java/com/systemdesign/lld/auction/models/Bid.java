package com.systemdesign.lld.auction.models;

import java.time.Instant;

public record Bid(String bidder, long amount, Instant placed) {}
