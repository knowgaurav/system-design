package com.systemdesign.lld.moviebooking;

import com.systemdesign.lld.moviebooking.enums.SeatStatus;
import com.systemdesign.lld.moviebooking.extensions.Hold;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** One screening. A hold covers the entire seat selection until a single deadline. */
public final class SeatLockManager {
    private final Set<String> seats;
    private final Set<String> sold = new HashSet<>();
    private final Map<UUID, Hold> holds = new HashMap<>();
    private final Duration timeout;

    public SeatLockManager(Set<String> seats, Duration timeout) {
        if (seats.isEmpty() || !timeout.isPositive()) {
            throw new IllegalArgumentException("Invalid screening");
        }
        this.seats = Set.copyOf(seats);
        this.timeout = timeout;
    }

    public synchronized Set<String> available(Instant now) {
        holds.values().removeIf(h -> !now.isBefore(h.expires()));
        var free = new HashSet<>(seats);
        free.removeAll(sold);
        holds.values().forEach(h -> free.removeAll(h.seats()));
        return Set.copyOf(free);
    }

    public synchronized Hold reserve(String customer, Set<String> selection, Instant now) {
        var hold = new Hold(UUID.randomUUID(), customer, selection, now.plus(timeout));
        if (customer.isBlank() || selection.isEmpty() || !seats.containsAll(hold.seats())) {
            throw new IllegalArgumentException("Invalid selection");
        }
        if (!available(now).containsAll(hold.seats())) {
            throw new IllegalStateException("Seat taken");
        }
        holds.put(hold.token(), hold);
        return hold;
    }

    public synchronized Hold confirm(UUID token, Instant now) {
        Hold hold = holds.remove(token);
        if (hold == null || !now.isBefore(hold.expires())) {
            throw new IllegalStateException("Hold unavailable");
        }
        sold.addAll(hold.seats());
        return hold;
    }

    public synchronized boolean cancel(UUID token) {
        return holds.remove(token) != null;
    }

    public synchronized void release(Set<String> seats) {
        sold.removeAll(seats);
    }

    public synchronized SeatStatus status(String seat, Instant now) {
        if (!seats.contains(seat)) {
            throw new IllegalArgumentException("Unknown seat");
        }
        if (sold.contains(seat)) {
            return SeatStatus.BOOKED;
        }
        return available(now).contains(seat) ? SeatStatus.FREE : SeatStatus.HELD;
    }
}
