package com.systemdesign.lld.splitwise.exceptions;

public final class InvalidSplitException extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;

    public InvalidSplitException(String message) {
        super(message);
    }
}
