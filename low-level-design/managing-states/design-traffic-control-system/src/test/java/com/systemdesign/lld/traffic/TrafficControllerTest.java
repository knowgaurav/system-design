package com.systemdesign.lld.traffic;

import com.systemdesign.lld.traffic.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.traffic.enums.LightColor;
import com.systemdesign.lld.traffic.extensions.Timing;

public final class TrafficControllerTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("cycle", TrafficControllerTest::cycle);
        run("exclusivePhases", TrafficControllerTest::exclusivePhases);
        run("fullCycle", TrafficControllerTest::fullCycle);
        run("safePreemption", TrafficControllerTest::safePreemption);
        run("adaptiveGreen", TrafficControllerTest::adaptiveGreen);
        run("observerRace", ConcurrencyDemo::observerRace);
        run("signalCycle", TrafficControllerTest::signalCycle);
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

    private static void cycle() {
        var lights = new IntersectionController(2, 1, 1);
        lights.tick();
        if (!(lights.northSouth() == LightColor.GREEN)) {
            throw new AssertionError("lights.northSouth()==LightColor.GREEN");
        }
        lights.tick();
        if (!(lights.northSouth() == LightColor.YELLOW)) {
            throw new AssertionError("lights.northSouth()==LightColor.YELLOW");
        }
        lights.tick();
        if (!(lights.northSouth() == LightColor.RED && lights.eastWest() == LightColor.RED)) {
            throw new AssertionError(
                    "lights.northSouth()==LightColor.RED&&lights.eastWest()==LightColor.RED");
        }
        lights.tick();
        if (!(lights.eastWest() == LightColor.GREEN)) {
            throw new AssertionError("lights.eastWest()==LightColor.GREEN");
        }
    }

    private static void exclusivePhases() {
        assertThrows(IllegalArgumentException.class, () -> new IntersectionController(1, 0, 1));
        var lights = new IntersectionController(7, 2, 1);
        for (int i = 0; i < 200; i++) {
            if (!(lights.northSouth() == LightColor.RED || lights.eastWest() == LightColor.RED)) {
                throw new AssertionError(
                        "lights.northSouth()==LightColor.RED||lights.eastWest()==LightColor.RED");
            }
            lights.tick();
        }
    }

    private static void fullCycle() {
        var lights = new IntersectionController(3, 2, 2);
        for (int i = 0; i < 14; i++) {
            lights.tick();
        }
        if (!(lights.northSouth() == LightColor.GREEN && lights.remaining() == 3)) {
            throw new AssertionError(
                    "lights.northSouth()==LightColor.GREEN&&lights.remaining()==3");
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

    private static void safePreemption() {
        var x = new TrafficControlSystem(8, 1, 1, Timing.FIXED);
        x.emergency(false);
        x.tick();
        check(x.state().north() == LightColor.YELLOW, "x.state().north()==LightColor.YELLOW");
        x.tick();
        x.pedestrian();
        x.tick();
        check(
                x.state().walk()
                        && x.state().north() == LightColor.RED
                        && x.state().east() == LightColor.RED,
                "x.state().walk()&&x.state().north()==LightColor.RED&&x.state().east()==LightColor.RED");
        for (int i = 0; i < 4; i++) {
            x.tick();
        }
        check(x.state().east() == LightColor.GREEN, "x.state().east()==LightColor.GREEN");
    }

    private static void adaptiveGreen() {
        var x = new TrafficControlSystem(2, 1, 1, Timing.ADAPTIVE);
        x.sensors(0, 5);
        for (int i = 0; i < 7; i++) {
            x.tick();
        }
        check(x.state().east() == LightColor.GREEN, "x.state().east()==LightColor.GREEN");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void signalCycle() {
        var light = new TrafficLight();
        check(light.color() == LightColor.RED, "light.color()==LightColor.RED");
        check(light.advance() == LightColor.GREEN, "light.advance()==LightColor.GREEN");
        check(light.advance() == LightColor.YELLOW, "light.advance()==LightColor.YELLOW");
        check(light.advance() == LightColor.RED, "light.advance()==LightColor.RED");
    }
}
