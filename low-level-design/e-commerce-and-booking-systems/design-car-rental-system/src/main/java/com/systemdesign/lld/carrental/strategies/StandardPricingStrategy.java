package com.systemdesign.lld.carrental.strategies;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public final class StandardPricingStrategy implements PricingStrategy {
    public long quote(long rate, LocalDate start, LocalDate end, int busy, int total) {
        return Math.multiplyExact(rate, ChronoUnit.DAYS.between(start, end));
    }
}
