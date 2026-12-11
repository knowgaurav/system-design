package com.systemdesign.lld.parkinglot;

import com.systemdesign.lld.parkinglot.enums.VehicleSize;
import com.systemdesign.lld.parkinglot.extensions.ParkingGarage;
import com.systemdesign.lld.parkinglot.extensions.Tariff;
import com.systemdesign.lld.parkinglot.models.Car;
import com.systemdesign.lld.parkinglot.models.ParkingFloor;
import com.systemdesign.lld.parkinglot.models.ParkingSpot;
import com.systemdesign.lld.parkinglot.strategies.BestFitStrategy;

import java.time.Instant;
import java.util.List;

public final class ParkingLotDemo {
    public static void main(String[] args) throws Exception {
        var lot = new ParkingGarage(100, Tariff.SURGE);
        lot.add("L1", VehicleSize.CAR, 15);
        var ticket = lot.enter("E", VehicleSize.CAR, Instant.EPOCH, true);
        System.out.println(
                "First hour plus four charging units = "
                        + lot.exit(ticket, Instant.EPOCH.plusSeconds(100), 4));

        var garage = new ParkingLot(100);
        new ParkingFloor(1, List.of(new ParkingSpot("A", VehicleSize.CAR))).register(garage);
        System.out.println(garage.park(new Car("C"), Instant.EPOCH, new BestFitStrategy()));
    }
}
