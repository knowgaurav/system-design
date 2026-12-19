package com.systemdesign.lld.amazon.exceptions;

public final class OutOfStockException extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;

    public OutOfStockException(String message) {
        super(message);
    }
}
