package com.systemdesign.lld.carrental.exceptions;

public final class CarRentalException extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;

    public CarRentalException(String message) {
        super(message);
    }
}
