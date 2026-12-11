package com.systemdesign.lld.parkinglot.strategies;

import com.systemdesign.lld.parkinglot.enums.VehicleSize;

public record FlatRateFeeStrategy(int rate) implements FeeStrategy {
    public long fee(VehicleSize size, long hours) {
        return rate;
    }
}
