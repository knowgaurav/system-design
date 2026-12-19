package com.systemdesign.lld.moviebooking.strategies.pricing;

@FunctionalInterface
public interface PricingStrategy {
    long unit(long base, int used, int total);
}
