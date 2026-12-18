package com.systemdesign.lld.amazonlocker;

class PackageExpiredException extends RuntimeException {
    public PackageExpiredException(String message) {
        super(message);
    }
}
