package com.systemdesign.lld.carrental.strategies;

import java.time.LocalDate;

@FunctionalInterface
public interface PricingStrategy {
    long quote(long rate, LocalDate start, LocalDate end, int busy, int total);
}
