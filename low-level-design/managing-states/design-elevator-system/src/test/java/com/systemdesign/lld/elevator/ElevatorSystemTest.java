package com.systemdesign.lld.elevator;

import com.systemdesign.lld.elevator.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.elevator.enums.Direction;
import com.systemdesign.lld.elevator.enums.DoorState;
import com.systemdesign.lld.elevator.enums.ElevatorState;
import com.systemdesign.lld.elevator.models.Door;
import com.systemdesign.lld.elevator.models.Elevator;
import com.systemdesign.lld.elevator.strategies.DispatchStrategy;
import com.systemdesign.lld.elevator.strategies.NearestElevatorStrategy;
import com.systemdesign.lld.elevator.strategies.ZoneBasedStrategy;

import java.util.Set;

public final class ElevatorSystemTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("reverseAfterLastStop", ElevatorSystemTest::reverseAfterLastStop);
        run("nearestCar", ElevatorSystemTest::nearestCar);
        run("requestCurrentFloor", ElevatorSystemTest::requestCurrentFloor);
        run("zoning", ElevatorSystemTest::zoning);
        run("priorityAndParking", ElevatorSystemTest::priorityAndParking);
        run("oneAssignment", ConcurrencyDemo::oneAssignment);
        run("zoneAndDoorSafety", ElevatorSystemTest::zoneAndDoorSafety);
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

    private static void reverseAfterLastStop() {
        var car = new Elevator(5);
        car.request(3);
        car.tick();
        car.request(0);
        car.request(2);
        car.request(2);
        car.tick();
        if (!(car.tick() && car.floor() == 2)) {
            throw new AssertionError("car.tick()&&car.floor()==2");
        }
        car.tick();
        if (!(car.tick() && car.floor() == 3)) {
            throw new AssertionError("car.tick()&&car.floor()==3");
        }
        car.tick();
        if (!(car.direction() == Direction.DOWN)) {
            throw new AssertionError("car.direction()==Direction.DOWN");
        }
        car.tick();
        car.tick();
        if (!(car.tick() && car.direction() == Direction.IDLE)) {
            throw new AssertionError("car.tick()&&car.direction()==Direction.IDLE");
        }
        assertThrows(IllegalArgumentException.class, () -> car.request(6));
    }

    private static void nearestCar() {
        var system = new ElevatorSystem(2, 8);
        var first = system.call(5);
        system.tick();
        system.tick();
        if (!(system.call(0) != first)) {
            throw new AssertionError("system.call(0)!=first");
        }
        if (!(system.call(3) == first)) {
            throw new AssertionError("system.call(3)==first");
        }
    }

    private static void requestCurrentFloor() {
        var car = new Elevator(2);
        car.request(0);
        if (!(car.tick() && car.floor() == 0)) {
            throw new AssertionError("car.tick()&&car.floor()==0");
        }
        if (!(!car.tick() && car.direction() == Direction.IDLE)) {
            throw new AssertionError("!car.tick()&&car.direction()==Direction.IDLE");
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

    private static void zoning() {
        var f = new ElevatorController(2, 12, DispatchStrategy.NEAREST);
        f.route(0, Set.of(0, 10));
        f.maintenance(1, true);
        assertThrows(IllegalStateException.class, () -> f.call(3, false));
        check(f.call(10, true) == 0, "f.call(10,true)==0");
    }

    private static void priorityAndParking() {
        var f = new ElevatorController(1, 12, DispatchStrategy.NEAREST);
        f.call(2, false);
        f.call(4, true);
        for (int i = 0; i < 4; i++) {
            f.tick();
        }
        check(f.floor(0) == 4, "f.floor(0)==4");
        for (int i = 0; i < 8; i++) {
            f.tick();
        }
        check(f.floor(0) == 0, "f.floor(0)==0");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void zoneAndDoorSafety() {
        var door = new Door();
        assertThrows(IllegalArgumentException.class, () -> door.open(ElevatorState.MOVING));
        door.open(ElevatorState.IDLE);
        check(door.state() == DoorState.OPEN, "door.state()==DoorState.OPEN");
        door.close();
        check(door.state() == DoorState.CLOSED, "door.state()==DoorState.CLOSED");
        check(
                new NearestElevatorStrategy().cost(3, 5, true) == 2,
                "new NearestElevatorStrategy().cost(3,5,true)==2");
        var zone = new ZoneBasedStrategy(4, 10);
        check(
                zone.cost(3, 5, true) > zone.cost(9, 5, true),
                "zone.cost(3,5,true)>zone.cost(9,5,true)");
    }
}
