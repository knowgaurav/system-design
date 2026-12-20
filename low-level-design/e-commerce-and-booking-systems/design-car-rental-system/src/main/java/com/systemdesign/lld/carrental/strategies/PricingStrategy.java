package com.systemdesign.lld.carrental;

interface PricingStrategy {
    double calculateCost(double dailyRate, int days);
}
