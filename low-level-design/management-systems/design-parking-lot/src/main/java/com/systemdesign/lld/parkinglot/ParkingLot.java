package com.systemdesign.lld.parkinglot;

import com.systemdesign.lld.parkinglot.enums.VehicleSize;
import com.systemdesign.lld.parkinglot.exceptions.ParkingException;
import com.systemdesign.lld.parkinglot.models.ParkingSpot;
import com.systemdesign.lld.parkinglot.models.ParkingTicket;
import com.systemdesign.lld.parkinglot.models.Vehicle;
import com.systemdesign.lld.parkinglot.strategies.SpotAllocationStrategy;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;

/** Allocates the smallest available bay that fits, breaking ties by spot id. */
public final class ParkingLot {
    private final Map<String, VehicleSize> spaces = new TreeMap<>();
    private final Map<String, ParkingTicket> active = new HashMap<>();
    private final Set<String> occupied = new HashSet<>();
    private final int hourlyRate;
    private long sequence;

    public ParkingLot(int hourlyRate) {
        if (hourlyRate < 0) {
            throw new IllegalArgumentException("Invalid rate");
        }
        this.hourlyRate = hourlyRate;
    }

    public synchronized void addSpot(String id, VehicleSize size) {
        if (id.isBlank() || spaces.putIfAbsent(id, Objects.requireNonNull(size)) != null) {
            throw new IllegalArgumentException("Invalid spot");
        }
    }

    public synchronized ParkingTicket park(String plate, VehicleSize size, Instant now) {
        return park(plate, size, now, id -> true);
    }

    public synchronized ParkingTicket park(
            String plate, VehicleSize size, Instant now, Predicate<String> allowed) {
        if (plate.isBlank() || active.containsKey(plate)) {
            throw new IllegalArgumentException("Invalid plate");
        }
        String spot =
                spaces.entrySet().stream()
                        .filter(
                                e ->
                                        allowed.test(e.getKey())
                                                && !occupied.contains(e.getKey())
                                                && e.getValue().compareTo(size) >= 0)
                        .min(Map.Entry.comparingByValue())
                        .orElseThrow(() -> new IllegalStateException("Full"))
                        .getKey();
        ParkingTicket ticket =
                new ParkingTicket(++sequence, plate, spot, Objects.requireNonNull(now));
        occupied.add(spot);
        active.put(plate, ticket);
        return ticket;
    }

    public synchronized long leave(ParkingTicket ticket, Instant now) {
        return leave(ticket, now, hourlyRate, 0);
    }

    public synchronized long leave(ParkingTicket ticket, Instant now, int rate, long extra) {
        if (rate < 0 || extra < 0) {
            throw new IllegalArgumentException();
        }
        if (!ticket.equals(active.get(ticket.plate())) || now.isBefore(ticket.entered())) {
            throw new IllegalArgumentException("Invalid exit");
        }
        Duration elapsed = Duration.between(ticket.entered(), now);
        long hours = elapsed.toHours();
        if (elapsed.compareTo(Duration.ofHours(hours)) > 0) {
            hours++;
        }
        long fee = Math.addExact(extra, Math.multiplyExact(Math.max(1, hours), rate));
        occupied.remove(ticket.spot());
        active.remove(ticket.plate());
        return fee;
    }

    public synchronized ParkingTicket park(
            Vehicle vehicle, Instant now, SpotAllocationStrategy policy) {
        var free =
                spaces.entrySet().stream()
                        .filter(e -> !occupied.contains(e.getKey()))
                        .map(e -> new ParkingSpot(e.getKey(), e.getValue()))
                        .toList();
        var spot = policy.choose(free, vehicle).orElseThrow(() -> new ParkingException("No spot"));
        return park(vehicle.plate(), vehicle.size(), now, spot.id()::equals);
    }
}
