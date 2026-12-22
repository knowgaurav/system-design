package com.systemdesign.lld.ridehailing.strategies.pricing;

public final class FlatRatePricingStrategy implements PricingStrategy {
    public long fare(long distance, int busy, int drivers) {
        return 150 + 25 * distance;
    }
}
