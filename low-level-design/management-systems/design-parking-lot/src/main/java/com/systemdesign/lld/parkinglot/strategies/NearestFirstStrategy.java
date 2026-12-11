package com.systemdesign.lld.parkinglot.strategies;

import com.systemdesign.lld.parkinglot.models.ParkingSpot;
import com.systemdesign.lld.parkinglot.models.Vehicle;

import java.util.List;
import java.util.Optional;

public final class NearestFirstStrategy implements SpotAllocationStrategy {
    public Optional<ParkingSpot> choose(List<ParkingSpot> free, Vehicle v) {
        return free.stream().filter(s -> s.fits(v)).findFirst();
    }
}
