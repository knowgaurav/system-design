package com.systemdesign.lld.elevator.observers;

import com.systemdesign.lld.elevator.enums.Direction;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class Display implements ElevatorObserver {
    private final Map<Integer, Integer> floors = new ConcurrentHashMap<>();

    public void show(int car, int floor, Direction direction) {
        floors.put(car, floor);
    }

    public int at(int car) {
        return floors.getOrDefault(car, 0);
    }
}
