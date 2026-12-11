package com.systemdesign.lld.parkinglot.exceptions;

public final class ParkingException extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;

    public ParkingException(String message) {
        super(message);
    }
}
