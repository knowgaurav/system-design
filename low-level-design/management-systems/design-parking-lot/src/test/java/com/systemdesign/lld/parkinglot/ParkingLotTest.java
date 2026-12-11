package com.systemdesign.lld.parkinglot;

import com.systemdesign.lld.parkinglot.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.parkinglot.enums.VehicleSize;
import com.systemdesign.lld.parkinglot.extensions.ParkingGarage;
import com.systemdesign.lld.parkinglot.extensions.Tariff;
import com.systemdesign.lld.parkinglot.models.Bike;
import com.systemdesign.lld.parkinglot.models.ParkingSpot;
import com.systemdesign.lld.parkinglot.models.Truck;
import com.systemdesign.lld.parkinglot.strategies.BestFitStrategy;
import com.systemdesign.lld.parkinglot.strategies.FlatRateFeeStrategy;
import com.systemdesign.lld.parkinglot.strategies.HourlyFeeStrategy;
import com.systemdesign.lld.parkinglot.strategies.NearestFirstStrategy;
import com.systemdesign.lld.parkinglot.strategies.VehicleBasedFeeStrategy;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public final class ParkingLotTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("allocationAndBilling", ParkingLotTest::allocationAndBilling);
        run("raceForLastSpace", ParkingLotTest::raceForLastSpace);
        run("exactHour", ParkingLotTest::exactHour);
        run("evOnly", ParkingLotTest::evOnly);
        run("surge", ParkingLotTest::surge);
        run("singleExit", ConcurrencyDemo::singleExit);
        run("policySelection", ParkingLotTest::policySelection);
        System.out.printf("Results: %d passed, %d failed%n", passed, failed);
        if (failed != 0) {
            throw new AssertionError(failed + " test(s) failed");
        }
    }

    private static void run(String name, Runnable test) {
        try {
            test.run();
            passed++;
            System.out.println("  [PASS] " + name);
        } catch (AssertionError | RuntimeException failure) {
            failed++;
            System.err.println("  [FAIL] " + name);
            failure.printStackTrace();
        }
    }

    private static void allocationAndBilling() {
        var lot = new ParkingLot(100);
        lot.addSpot("A", VehicleSize.TRUCK);
        lot.addSpot("B", VehicleSize.CAR);
        var ticket = lot.park("red", VehicleSize.CAR, Instant.EPOCH);
        if (!(ticket.spot().equals("B"))) {
            throw new AssertionError("ticket.spot().equals(\"B\")");
        }
        assertThrows(
                IllegalArgumentException.class,
                () -> lot.park("red", VehicleSize.CAR, Instant.EPOCH));
        if (!(lot.leave(ticket, Instant.EPOCH.plusSeconds(3601)) == 200)) {
            throw new AssertionError("lot.leave(ticket,Instant.EPOCH.plusSeconds(3601))==200");
        }
        assertThrows(IllegalArgumentException.class, () -> lot.leave(ticket, Instant.EPOCH));
    }

    private static void raceForLastSpace() {
        var lot = new ParkingLot(10);
        lot.addSpot("A", VehicleSize.CAR);
        var wins = new AtomicInteger();
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 24; i++) {
                String plate = "plate" + i;
                pool.execute(
                        () -> {
                            try {
                                lot.park(plate, VehicleSize.CAR, Instant.EPOCH);
                                wins.incrementAndGet();
                            } catch (IllegalStateException full) {
                                /* already taken */
                            }
                        });
            }
        }
        if (!(wins.get() == 1)) {
            throw new AssertionError("wins.get()==1");
        }
    }

    private static void exactHour() {
        var lot = new ParkingLot(175);
        lot.addSpot("A", VehicleSize.CAR);
        assertThrows(
                IllegalStateException.class, () -> lot.park("X", VehicleSize.TRUCK, Instant.EPOCH));
        var ticket = lot.park("X", VehicleSize.CAR, Instant.EPOCH);
        if (!(lot.leave(ticket, Instant.EPOCH.plusSeconds(3600)) == 175)) {
            throw new AssertionError("lot.leave(ticket,Instant.EPOCH.plusSeconds(3600))==175");
        }
    }

    private static void assertThrows(Class<? extends RuntimeException> type, Runnable operation) {
        try {
            operation.run();
        } catch (RuntimeException error) {
            if (type.isInstance(error)) {
                return;
            }
            throw new AssertionError("Expected " + type.getSimpleName(), error);
        }
        throw new AssertionError("Expected " + type.getSimpleName());
    }

    private static void evOnly() {
        var lot = new ParkingGarage(100, Tariff.STANDARD);
        lot.add("A", VehicleSize.CAR, 5);
        assertThrows(
                IllegalStateException.class,
                () -> lot.enter("A", VehicleSize.CAR, Instant.EPOCH, false));
        var t = lot.enter("E", VehicleSize.CAR, Instant.EPOCH, true);
        check(lot.exit(t, Instant.EPOCH, 3) == 115, "lot.exit(t,Instant.EPOCH,3)==115");
    }

    private static void surge() {
        var lot = new ParkingGarage(100, Tariff.SURGE);
        for (int i = 0; i < 5; i++) {
            lot.add("L" + i, VehicleSize.CAR, 0);
        }
        for (int i = 0; i < 4; i++) {
            lot.enter("A" + i, VehicleSize.CAR, Instant.EPOCH, false);
        }
        var t = lot.enter("B", VehicleSize.CAR, Instant.EPOCH, false);
        check(lot.exit(t, Instant.EPOCH, 0) == 200, "lot.exit(t,Instant.EPOCH,0)==200");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void policySelection() {
        var lot = new ParkingLot(100);
        var bike = new Bike("bike");
        var truck = new Truck("truck");
        var big = new ParkingSpot("L", truck.size());
        var small = new ParkingSpot("S", bike.size());
        var free = List.of(big, small);
        check(
                new NearestFirstStrategy().choose(free, bike).orElseThrow().equals(big),
                "new NearestFirstStrategy().choose(free,bike).orElseThrow().equals(big)");
        check(
                new BestFitStrategy().choose(free, bike).orElseThrow().equals(small),
                "new BestFitStrategy().choose(free,bike).orElseThrow().equals(small)");
        check(
                new FlatRateFeeStrategy(200).fee(bike.size(), 3) == 200,
                "new FlatRateFeeStrategy(200).fee(bike.size(),3)==200");
        check(
                new HourlyFeeStrategy(80).fee(bike.size(), 3) == 240,
                "new HourlyFeeStrategy(80).fee(bike.size(),3)==240");
        check(
                new VehicleBasedFeeStrategy(Map.of(truck.size(), 200)).fee(truck.size(), 3) == 600,
                "new VehicleBasedFeeStrategy(Map.of(truck.size(),200)).fee(truck.size(),3)==600");
    }
}
