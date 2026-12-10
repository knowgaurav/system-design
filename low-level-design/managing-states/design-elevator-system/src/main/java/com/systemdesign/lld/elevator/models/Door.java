package com.systemdesign.lld.elevator.models;

import com.systemdesign.lld.elevator.enums.DoorState;
import com.systemdesign.lld.elevator.enums.ElevatorState;
import com.systemdesign.lld.elevator.exceptions.ElevatorException;

public final class Door {
    private DoorState state = DoorState.CLOSED;

    public synchronized void open(ElevatorState car) {
        if (car == ElevatorState.MOVING) {
            throw new ElevatorException("Moving");
        }
        state = DoorState.OPEN;
    }

    public synchronized void close() {
        state = DoorState.CLOSED;
    }

    public synchronized DoorState state() {
        return state;
    }
}
