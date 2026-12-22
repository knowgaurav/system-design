package com.systemdesign.lld.ridehailing.strategies.pricing;

public record VehicleBasedPricingStrategy(int perUnit) implements PricingStrategy {
    public VehicleBasedPricingStrategy {
        if (perUnit < 0) {
            throw new IllegalArgumentException();
        }
    }

    public long fare(long distance, int busy, int drivers) {
        long price = Math.addExact(150, Math.multiplyExact(distance, perUnit));
        return busy * 2 >= drivers ? Math.addExact(price, price / 2) : price;
    }
}
