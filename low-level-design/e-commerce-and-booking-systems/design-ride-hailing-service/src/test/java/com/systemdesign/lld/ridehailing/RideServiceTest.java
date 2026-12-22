package com.systemdesign.lld.ridehailing;

import com.systemdesign.lld.ridehailing.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.ridehailing.enums.DriverStatus;
import com.systemdesign.lld.ridehailing.enums.RideType;
import com.systemdesign.lld.ridehailing.enums.TripStatus;
import com.systemdesign.lld.ridehailing.models.Driver;
import com.systemdesign.lld.ridehailing.models.Location;
import com.systemdesign.lld.ridehailing.models.Rider;
import com.systemdesign.lld.ridehailing.models.Trip;
import com.systemdesign.lld.ridehailing.models.Vehicle;
import com.systemdesign.lld.ridehailing.states.AssignedState;
import com.systemdesign.lld.ridehailing.states.RequestedState;
import com.systemdesign.lld.ridehailing.strategies.matching.DriverMatchingStrategy;
import com.systemdesign.lld.ridehailing.strategies.pricing.VehicleBasedPricingStrategy;

import java.util.List;

public final class RideServiceTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("dispatch", RideServiceTest::dispatch);
        run("cancelBeforePickup", RideServiceTest::cancelBeforePickup);
        run("driverRelocation", RideServiceTest::driverRelocation);
        run("sharedFare", RideServiceTest::sharedFare);
        run("surge", RideServiceTest::surge);
        run("dispatchRace", ConcurrencyDemo::dispatchRace);
        run("availableDriversOnly", RideServiceTest::availableDriversOnly);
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

    private static void dispatch() {
        var service = new RideSharingService();
        var start = new Location(0, 0);
        var end = new Location(3, 4);
        service.online("A", end);
        service.online("B", start);
        var ride = service.request("M", start, end);
        if (!(ride.driver().equals("B") && ride.fare() == 325)) {
            throw new AssertionError("ride.driver().equals(\"B\")&&ride.fare()==325");
        }
        if (!(service.request("N", start, end).driver().equals("A"))) {
            throw new AssertionError("service.request(\"N\",start,end).driver().equals(\"A\")");
        }
        assertThrows(IllegalStateException.class, () -> service.request("O", start, end));
        service.update(ride.id(), Trip.Status.STARTED);
        service.update(ride.id(), Trip.Status.FINISHED);
        if (!(service.request("O", end, start).driver().equals("B"))) {
            throw new AssertionError("service.request(\"O\",end,start).driver().equals(\"B\")");
        }
    }

    private static void cancelBeforePickup() {
        var service = new RideSharingService();
        var start = new Location(0, 0);
        var end = new Location(3, 4);
        service.online("B", start);
        var ride = service.request("M", start, end);
        assertThrows(
                IllegalStateException.class, () -> service.update(ride.id(), Trip.Status.FINISHED));
        service.update(ride.id(), Trip.Status.CANCELLED);
        if (!(service.request("N", end, start).driver().equals("B"))) {
            throw new AssertionError("service.request(\"N\",end,start).driver().equals(\"B\")");
        }
    }

    private static void driverRelocation() {
        var service = new RideSharingService();
        var start = new Location(0, 0);
        var end = new Location(10, 0);
        service.online("A", start);
        service.online("B", new Location(9, 0));
        var trip = service.request("R", start, end);
        service.update(trip.id(), Trip.Status.STARTED);
        assertThrows(
                IllegalStateException.class,
                () -> service.update(trip.id(), Trip.Status.CANCELLED));
        service.update(trip.id(), Trip.Status.FINISHED);
        if (!(service.request("S", end, start).driver().equals("A"))) {
            throw new AssertionError("service.request(\"S\",end,start).driver().equals(\"A\")");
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

    private static void sharedFare() {
        var s = new RideSharingService();
        var a = new Location(0, 0);
        var b = new Location(1, 0);
        s.online("D", a);
        s.pool("A", a, b);
        s.pool("B", a, b);
        check(s.share(1, "A") + s.share(1, "B") == 175, "s.share(1,\"A\")+s.share(1,\"B\")==175");
        s.update(1, Trip.Status.STARTED);
        s.update(1, Trip.Status.FINISHED);
        s.rate(1, "A", 4);
        check(s.rating("D") == 4, "s.rating(\"D\")==4");
    }

    private static void surge() {
        var s = new RideSharingService();
        s.pricing(new VehicleBasedPricingStrategy(25));
        var a = new Location(0, 0);
        var b = new Location(1, 0);
        s.online("D", a);
        s.online("E", a);
        check(
                s.request("A", a, b).fare() < s.request("B", a, b).fare(),
                "s.request(\"A\",a,b).fare()<s.request(\"B\",a,b).fare()");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void availableDriversOnly() {
        var start = new Location(0, 0);
        var end = new Location(4, 2);
        var driver = new Driver("Lee", end, new Vehicle("1", 4), DriverStatus.AVAILABLE);
        var busy = new Driver("Jo", start, new Vehicle("2", 4), DriverStatus.ASSIGNED);
        var chosen =
                DriverMatchingStrategy.NEAREST.choose(start, List.of(driver, busy)).orElseThrow();
        var service = new RideSharingService();
        service.online(chosen.name(), chosen.position());
        var trip = service.request(new Rider("A"), start, end, RideType.PRIVATE);
        check(
                trip.driver().equals(driver.name())
                        && trip.tripStatus() == TripStatus.ASSIGNED
                        && new RequestedState().allows(new AssignedState()),
                "trip.driver().equals(driver.name())&&trip.tripStatus()==TripStatus.ASSIGNED&&new"
                    + " RequestedState().allows(new AssignedState())");
    }
}
