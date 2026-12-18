package com.systemdesign.lld.amazonlocker.exceptions;

public final class InvalidCodeException extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;

    public InvalidCodeException(String message) {
        super(message);
    }
}
