package com.systemdesign.lld.parkinglot.extensions;

import com.systemdesign.lld.parkinglot.ParkingLot;
import com.systemdesign.lld.parkinglot.enums.VehicleSize;
import com.systemdesign.lld.parkinglot.models.ParkingTicket;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

public final class ParkingGarage {
    private final ParkingLot lot;
    private final int rate;
    private final Tariff tariff;
    private final Map<String, Integer> chargers = new HashMap<>();
    private final Map<ParkingTicket, Integer> active = new HashMap<>();
    private int total;

    public ParkingGarage(int rate, Tariff tariff) {
        this.rate = rate;
        this.tariff = tariff;
        lot = new ParkingLot(rate);
    }

    public synchronized void add(String id, VehicleSize size, int chargingRate) {
        if (chargingRate < 0) {
            throw new IllegalArgumentException();
        }
        lot.addSpot(id, size);
        total++;
        if (chargingRate > 0) {
            chargers.put(id, chargingRate);
        }
    }

    public synchronized int free() {
        return total - active.size();
    }

    public synchronized ParkingTicket enter(
            String plate, VehicleSize size, Instant now, boolean electric) {
        if (free() == 0) {
            throw new IllegalStateException("Full");
        }
        int price = tariff.hourly(rate, active.size(), total);
        if (price < 0) {
            throw new IllegalArgumentException();
        }
        ParkingTicket ticket =
                lot.park(plate, size, now, id -> electric == chargers.containsKey(id));
        active.put(ticket, price);
        return ticket;
    }

    public synchronized long exit(ParkingTicket ticket, Instant now, int units) {
        if (!active.containsKey(ticket)
                || units < 0
                || units > 0 && !chargers.containsKey(ticket.spot())) {
            throw new IllegalArgumentException();
        }
        long fee =
                lot.leave(
                        ticket,
                        now,
                        active.get(ticket),
                        (long) units * chargers.getOrDefault(ticket.spot(), 0));
        active.remove(ticket);
        return fee;
    }
}
