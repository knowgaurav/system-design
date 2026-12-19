package com.systemdesign.lld.moviebooking.strategies.pricing;

public final class WeekendPricingStrategy implements PricingStrategy {
    public long unit(long base, int used, int total) {
        return new WeekdayPricingStrategy().unit(base + base / 5, used, total);
    }
}
