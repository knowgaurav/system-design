package com.systemdesign.lld.stockexchange.exceptions;

public final class InsufficientFundsException extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;

    public InsufficientFundsException(String message) {
        super(message);
    }
}
