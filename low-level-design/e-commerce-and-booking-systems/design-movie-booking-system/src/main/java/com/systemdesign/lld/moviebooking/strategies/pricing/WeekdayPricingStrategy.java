package com.systemdesign.lld.moviebooking.strategies.pricing;

public final class WeekdayPricingStrategy implements PricingStrategy {
    public long unit(long base, int used, int total) {
        return used * 4L >= 3L * total ? base + base / 4 : base;
    }
}
