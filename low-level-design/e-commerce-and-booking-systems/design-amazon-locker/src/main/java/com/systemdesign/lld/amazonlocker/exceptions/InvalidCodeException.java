package com.systemdesign.lld.amazonlocker;

class InvalidCodeException extends RuntimeException {
    public InvalidCodeException(String message) {
        super(message);
    }
}
