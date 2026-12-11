package com.systemdesign.lld.parkinglot;

public class ParkingLotTest {
    public static void main(String[] args) throws Exception {
        if (!ParkingLotTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var spot = new ParkingSpot("A", VehicleSize.MEDIUM);
        assert !spot.canFitVehicle(VehicleSize.LARGE);
        spot.parkVehicle(new Car("CAR"));
        assert !spot.isAvailable();
        spot.unparkVehicle();
        assert spot.isAvailable();
        System.out.println("Passed — Spot sizing and release");
    }
}
