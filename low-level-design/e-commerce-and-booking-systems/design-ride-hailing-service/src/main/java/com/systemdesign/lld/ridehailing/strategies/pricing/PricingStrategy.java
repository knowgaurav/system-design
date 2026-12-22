package com.systemdesign.lld.ridehailing.strategies.pricing;

@FunctionalInterface
public interface PricingStrategy {
    long fare(long distance, int busy, int drivers);
}
