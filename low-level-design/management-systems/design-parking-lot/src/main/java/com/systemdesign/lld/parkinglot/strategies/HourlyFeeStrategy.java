package com.systemdesign.lld.parkinglot.strategies;

import com.systemdesign.lld.parkinglot.enums.VehicleSize;

public record HourlyFeeStrategy(int rate) implements FeeStrategy {
    public long fee(VehicleSize size, long hours) {
        return Math.multiplyExact(rate, hours);
    }
}
