package com.systemdesign.lld.elevator.exceptions;

public final class ElevatorException extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;

    public ElevatorException(String message) {
        super(message);
    }
}
