package com.systemdesign.lld.auction.models;

import com.systemdesign.lld.auction.enums.AuctionState;
import com.systemdesign.lld.auction.observer.AuctionObserver;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

/** Ascending bids with a fixed deadline and a private reserve. */
public final class Auction {
    private final String seller;
    private final long reserve;
    private final Instant deadline;
    private final List<Bid> bids = new ArrayList<>();
    private boolean closed;

    public Auction(String seller, long reserve, Instant deadline) {
        if (seller.isBlank() || reserve < 1) {
            throw new IllegalArgumentException("Invalid auction");
        }
        this.seller = seller;
        this.reserve = reserve;
        this.deadline = Objects.requireNonNull(deadline);
    }

    public void bid(String bidder, long amount, Instant now) {
        Bid placed;
        synchronized (this) {
            if (closed || !now.isBefore(deadline)) {
                throw new IllegalStateException("Auction ended");
            }
            if (bidder.isBlank() || seller.equals(bidder) || amount < 1) {
                throw new IllegalArgumentException("Invalid bidder or amount");
            }
            if (!bids.isEmpty()
                    && (amount <= bids.getLast().amount()
                            || now.isBefore(bids.getLast().placed()))) {
                throw new IllegalArgumentException("Stale bid");
            }
            if (!maxima.isEmpty()) {
                throw new IllegalStateException("Use proxy bidding for this auction");
            }
            placed = new Bid(bidder, amount, now);
            bids.add(placed);
        }
        for (var observer : observers) {
            observer.onEvent(placed);
        }
    }

    public synchronized List<Bid> history() {
        return List.copyOf(bids);
    }

    public synchronized Optional<Bid> close(Instant now) {
        if (now.isBefore(deadline)) {
            throw new IllegalStateException("Auction still open");
        }
        closed = true;
        if (bids.isEmpty() || bids.getLast().amount() < reserve) {
            return Optional.empty();
        }
        return Optional.of(bids.getLast());
    }

    private final Map<String, Long> maxima = new LinkedHashMap<>();
    private final List<AuctionObserver> observers = new CopyOnWriteArrayList<>();

    public void observe(AuctionObserver observer) {
        observers.add(observer);
    }

    public Bid proxy(String bidder, long maximum, Instant now) {
        Bid result;
        synchronized (this) {
            if (maxima.isEmpty() && !bids.isEmpty()) {
                throw new IllegalStateException("Manual auction");
            }
            if (closed || !now.isBefore(deadline)) {
                throw new IllegalStateException("Closed");
            }
            if (seller.equals(bidder)
                    || bidder.isBlank()
                    || maximum <= maxima.getOrDefault(bidder, 0L)
                    || !bids.isEmpty()
                            && (maximum <= bids.getLast().amount()
                                    || now.isBefore(bids.getLast().placed()))) {
                throw new IllegalArgumentException("Invalid maximum");
            }
            maxima.put(bidder, maximum);
            var ranked =
                    maxima.entrySet().stream()
                            .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                            .toList();
            var best = ranked.getFirst();
            long second = ranked.size() > 1 ? ranked.get(1).getValue() : 0;
            long price = Math.min(best.getValue(), second == Long.MAX_VALUE ? second : second + 1);
            if (best.getValue() >= reserve) {
                price = Math.max(price, reserve);
            }
            if (!bids.isEmpty()) {
                price = Math.max(price, bids.getLast().amount());
            }
            result = new Bid(best.getKey(), price, now);
            if (bids.isEmpty() || price > bids.getLast().amount()) {
                bids.add(result);
            }
        }
        for (var listener : observers) {
            listener.onEvent(result);
        }
        return result;
    }

    public synchronized AuctionState state() {
        return closed ? AuctionState.CLOSED : AuctionState.OPEN;
    }
}
