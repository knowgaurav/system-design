package com.systemdesign.concurrency.ticketbookingsystem;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.LongSupplier;

public final class TicketBookingSystem {
    private final Set<String> seats;
    private final Map<Long, Hold> holds = new HashMap<>();
    private final Map<Long, Hold> bookings = new HashMap<>();
    private final LongSupplier clock;
    private long sequence;

    public TicketBookingSystem(Set<String> seats, LongSupplier clock) {
        this.seats = Set.copyOf(seats);
        this.clock = Objects.requireNonNull(clock);
    }

    public synchronized Optional<Hold> holdSeats(Set<String> requested, String user, Duration ttl) {
        var group = Set.copyOf(requested);
        long duration = ttl.toNanos();
        if (duration <= 0 || group.isEmpty()) throw new IllegalArgumentException();
        long now = clock.getAsLong();
        if (!freeAt(now).containsAll(group)) return Optional.empty();
        var hold = new Hold(++sequence, Objects.requireNonNull(user), group, now + duration);
        holds.put(hold.id(), hold);
        return Optional.of(hold);
    }

    public synchronized boolean confirmBooking(long id, String user) {
        expire(clock.getAsLong());
        Hold hold = holds.get(id);
        if (hold == null || !hold.user().equals(user)) return false;
        bookings.put(id, holds.remove(id));
        return true;
    }

    public synchronized boolean releaseHold(long id, String user) {
        expire(clock.getAsLong());
        var hold = holds.get(id);
        return hold != null && hold.user().equals(user) && holds.remove(id, hold);
    }

    public synchronized Set<String> availableSeats() {
        return freeAt(clock.getAsLong());
    }

    public synchronized Optional<Hold> booking(long id) {
        return Optional.ofNullable(bookings.get(id));
    }

    private void expire(long now) {
        holds.values().removeIf(h -> now - h.deadline() >= 0);
    }

    private Set<String> freeAt(long now) {
        expire(now);
        var free = new TreeSet<>(seats);
        holds.values().forEach(h -> free.removeAll(h.seats()));
        bookings.values().forEach(b -> free.removeAll(b.seats()));
        return free;
    }
}
