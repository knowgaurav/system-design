package com.systemdesign.lld.parkinglot.strategies;

import com.systemdesign.lld.parkinglot.enums.VehicleSize;

@FunctionalInterface
public interface FeeStrategy {
    long fee(VehicleSize size, long hours);
}
