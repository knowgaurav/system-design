package com.systemdesign.lld.parkinglot.models;

import com.systemdesign.lld.parkinglot.ParkingLot;

import java.util.List;

public record ParkingFloor(int number, List<ParkingSpot> spots) {
    public ParkingFloor {
        spots = List.copyOf(spots);
    }

    public void register(ParkingLot lot) {
        for (var s : spots) {
            lot.addSpot(number + "-" + s.id(), s.size());
        }
    }
}
