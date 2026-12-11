package com.systemdesign.lld.parkinglot;

import java.util.List;

interface SpotAllocationStrategy {
    ParkingSpot findSpot(List<ParkingFloor> floors, VehicleSize size);
}
