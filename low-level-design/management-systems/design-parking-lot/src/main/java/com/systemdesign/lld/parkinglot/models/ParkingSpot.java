package com.systemdesign.lld.parkinglot.models;

import com.systemdesign.lld.parkinglot.enums.VehicleSize;

public record ParkingSpot(String id, VehicleSize size) {
    public boolean fits(Vehicle v) {
        return size.compareTo(v.size()) >= 0;
    }
}
