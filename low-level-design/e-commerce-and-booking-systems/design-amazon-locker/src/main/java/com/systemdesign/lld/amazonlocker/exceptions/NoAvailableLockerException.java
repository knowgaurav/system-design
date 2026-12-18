package com.systemdesign.lld.amazonlocker.exceptions;

public final class NoAvailableLockerException extends IllegalStateException {
    private static final long serialVersionUID = 1L;

    public NoAvailableLockerException(String message) {
        super(message);
    }
}
