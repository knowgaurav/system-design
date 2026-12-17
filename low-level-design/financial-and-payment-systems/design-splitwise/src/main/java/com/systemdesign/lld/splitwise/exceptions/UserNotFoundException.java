package com.systemdesign.lld.splitwise.exceptions;

public final class UserNotFoundException extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;

    public UserNotFoundException(String message) {
        super(message);
    }
}
