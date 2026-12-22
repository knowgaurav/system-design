package com.systemdesign.lld.ridehailing;

public class RideServiceTest {
    public static void main(String[] args) throws Exception {
        if (!RideServiceTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var pickup = new Location(0, 0);
        var destination = new Location(3, 4);
        assert pickup.distanceTo(destination) == 5;
        assert pickup.distanceTo(pickup) == 0;
        System.out.println("Passed — Pickup and destination distance");
    }
}
