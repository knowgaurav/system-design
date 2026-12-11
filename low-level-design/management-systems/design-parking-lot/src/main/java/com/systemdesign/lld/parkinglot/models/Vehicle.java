package com.systemdesign.lld.parkinglot.models;

import com.systemdesign.lld.parkinglot.enums.VehicleSize;

public interface Vehicle {
    String plate();

    VehicleSize size();
}
