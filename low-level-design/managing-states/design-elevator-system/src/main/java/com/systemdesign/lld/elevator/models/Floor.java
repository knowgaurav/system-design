package com.systemdesign.lld.elevator.models;

import com.systemdesign.lld.elevator.exceptions.ElevatorException;

public record Floor(int level) {
    public Floor {
        if (level < 0) {
            throw new ElevatorException("Invalid level");
        }
    }
}
