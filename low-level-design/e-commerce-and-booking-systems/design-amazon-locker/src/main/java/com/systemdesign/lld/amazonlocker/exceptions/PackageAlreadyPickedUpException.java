package com.systemdesign.lld.amazonlocker.exceptions;

public final class PackageAlreadyPickedUpException extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;

    public PackageAlreadyPickedUpException(String message) {
        super(message);
    }
}
