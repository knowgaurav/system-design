package com.systemdesign.lld.parkinglot.strategies;

import com.systemdesign.lld.parkinglot.models.ParkingSpot;
import com.systemdesign.lld.parkinglot.models.Vehicle;

import java.util.List;
import java.util.Optional;

@FunctionalInterface
public interface SpotAllocationStrategy {
    Optional<ParkingSpot> choose(List<ParkingSpot> free, Vehicle vehicle);
}
