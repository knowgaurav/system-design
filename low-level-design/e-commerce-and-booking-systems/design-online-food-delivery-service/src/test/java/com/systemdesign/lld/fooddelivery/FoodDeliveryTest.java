package com.systemdesign.lld.fooddelivery;

public class FoodDeliveryTest {
    public static void main(String[] args) throws Exception {
        if (!FoodDeliveryTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var a = new Address("A", "City", "0", 0, 0);
        var b = new Address("B", "City", "0", 3, 4);
        assert a.distanceTo(b) == 5;
        assert b.distanceTo(a) == 5;
        System.out.println("Passed — Distance between delivery addresses");
    }
}
