package com.systemdesign.lld.amazonlocker.exceptions;

public final class PackageExpiredException extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;

    public PackageExpiredException(String message) {
        super(message);
    }
}
