package com.systemdesign.lld.moviebooking;

import com.systemdesign.lld.moviebooking.extensions.Hold;
import com.systemdesign.lld.moviebooking.models.Booking;
import com.systemdesign.lld.moviebooking.models.Show;
import com.systemdesign.lld.moviebooking.strategies.payment.PaymentStrategy;
import com.systemdesign.lld.moviebooking.strategies.pricing.PricingStrategy;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

public final class BookingManager {
    private record Request(String customer, int count) {}

    private final SeatLockManager locks;
    private final Show show;
    private final Queue<Request> waiting = new ArrayDeque<>();
    private final Map<UUID, Booking> confirmed = new HashMap<>();
    private final Set<UUID> paying = new HashSet<>();
    private final Map<UUID, Long> prices = new HashMap<>();
    private final PricingStrategy pricing;

    public BookingManager(Show show, Duration ttl, PricingStrategy pricing) {
        this.show = show;
        this.pricing = pricing;
        this.locks = new SeatLockManager(show.screen().codes(), ttl);
    }

    public synchronized Optional<Hold> reserve(String user, int count, Instant now) {
        if (count <= 0
                || count > show.screen().columns()
                || user.isBlank()
                || !now.isBefore(show.start())) {
            throw new IllegalArgumentException();
        }
        if (!waiting.isEmpty()) {
            waiting.add(new Request(user, count));
            return Optional.empty();
        }
        var offer = find(user, count, now);
        if (offer.isEmpty()) {
            waiting.add(new Request(user, count));
        }
        return offer;
    }

    private Optional<Hold> find(String user, int count, Instant now) {
        var free = locks.available(now);
        for (String row : show.screen().rows()) {
            Set<String> run = new LinkedHashSet<>();
            for (int i = 1; i <= show.screen().columns(); i++) {
                String seat = row + i;
                if (!free.contains(seat)) {
                    run.clear();
                    continue;
                }
                run.add(seat);
                if (run.size() == count) {
                    int total = show.screen().codes().size();
                    long price =
                            Math.multiplyExact(
                                    count, pricing.unit(show.price(), total - free.size(), total));
                    var hold = locks.reserve(user, run, now);
                    prices.put(hold.token(), price);
                    return Optional.of(hold);
                }
            }
        }
        return Optional.empty();
    }

    public synchronized Optional<Hold> promote(Instant now) {
        if (waiting.isEmpty() || !now.isBefore(show.start())) {
            return Optional.empty();
        }
        var request = waiting.element();
        var hold = find(request.customer, request.count, now);
        if (hold.isPresent()) {
            waiting.remove();
        }
        return hold;
    }

    public Booking pay(UUID token, Supplier<Instant> time, PaymentStrategy gateway) {
        long amount;
        synchronized (this) {
            if (!prices.containsKey(token) || !paying.add(token)) {
                throw new IllegalStateException("Invalid hold");
            }
            amount = prices.get(token);
        }
        boolean charged = false;
        try {
            if (!gateway.charge(amount)) {
                throw new IllegalStateException("Payment declined");
            }
            charged = true;
            synchronized (this) {
                Instant now = time.get();
                if (!now.isBefore(show.start())) {
                    throw new IllegalStateException("Started");
                }
                var booking = new Booking(locks.confirm(token, now), amount);
                confirmed.put(token, booking);
                return booking;
            }
        } catch (RuntimeException failed) {
            if (charged) {
                gateway.refund(amount);
            }
            throw failed;
        } finally {
            synchronized (this) {
                prices.remove(token);
                paying.remove(token);
                locks.cancel(token);
            }
        }
    }

    public synchronized void cancel(UUID token, Instant now, PaymentStrategy gateway) {
        Booking b = confirmed.get(token);
        if (b == null || now.isAfter(show.start().minus(Duration.ofHours(1)))) {
            throw new IllegalStateException("Refund unavailable");
        }
        gateway.refund(b.price());
        locks.release(b.hold().seats());
        confirmed.remove(token);
    }
}
