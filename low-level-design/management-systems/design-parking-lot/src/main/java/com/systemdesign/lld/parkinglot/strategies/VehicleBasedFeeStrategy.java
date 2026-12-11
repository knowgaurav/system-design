package com.systemdesign.lld.parkinglot.strategies;

import com.systemdesign.lld.parkinglot.enums.VehicleSize;

import java.util.Map;

public record VehicleBasedFeeStrategy(Map<VehicleSize, Integer> rates) implements FeeStrategy {
    public VehicleBasedFeeStrategy {
        rates = Map.copyOf(rates);
    }

    public long fee(VehicleSize size, long hours) {
        return Math.multiplyExact(rates.get(size), hours);
    }
}
