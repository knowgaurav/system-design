package com.systemdesign.lld.elevator;

import com.systemdesign.lld.elevator.models.Elevator;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Route a hall call to the closest car. Each car services its ordered stops in the current
 * direction before reversing.
 */
public final class ElevatorSystem {
    private final List<Elevator> cars;

    public ElevatorSystem(int count, int top) {
        if (count < 1) {
            throw new IllegalArgumentException("No cars");
        }
        cars = IntStream.range(0, count).mapToObj(i -> new Elevator(top)).toList();
    }

    public synchronized Elevator call(int floor) {
        var nearest =
                cars.stream()
                        .min(Comparator.comparingInt(car -> Math.abs(car.floor() - floor)))
                        .orElseThrow();
        nearest.request(floor);
        return nearest;
    }

    public synchronized void tick() {
        cars.forEach(Elevator::tick);
    }
}
