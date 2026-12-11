package com.systemdesign.lld.parkinglot.models;

import com.systemdesign.lld.parkinglot.enums.VehicleSize;

public record Truck(String plate) implements Vehicle {
    public VehicleSize size() {
        return VehicleSize.TRUCK;
    }
}
