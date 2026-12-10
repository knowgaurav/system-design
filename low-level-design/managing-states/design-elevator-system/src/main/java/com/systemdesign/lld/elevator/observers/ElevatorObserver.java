package com.systemdesign.lld.elevator.observers;

import com.systemdesign.lld.elevator.enums.Direction;

@FunctionalInterface
public interface ElevatorObserver {
    void show(int car, int floor, Direction direction);
}
