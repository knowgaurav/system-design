package com.systemdesign.lld.parkinglot.models;

import com.systemdesign.lld.parkinglot.enums.VehicleSize;

public record Car(String plate) implements Vehicle {
    public VehicleSize size() {
        return VehicleSize.CAR;
    }
}
