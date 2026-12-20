package com.systemdesign.lld.carrental;

public class CarRentalTest {
    public static void main(String[] args) throws Exception {
        if (!CarRentalTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        assert new StandardPricingStrategy().calculateCost(40, 3) == 120;
        assert new WeekendPricingStrategy(1.5).calculateCost(40, 2) == 120;
        System.out.println("Passed — Base rate and weekend multiplier");
    }
}
