package com.systemdesign.lld.inventory.strategies;

public record ThresholdRestockStrategy(int minimum) implements RestockStrategy {
    public boolean needed(int available) {
        return available <= minimum;
    }
}
