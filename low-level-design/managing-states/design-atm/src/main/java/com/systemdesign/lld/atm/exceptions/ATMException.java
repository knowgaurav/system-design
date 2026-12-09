package com.systemdesign.lld.atm.exceptions;

public final class ATMException extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;

    public ATMException(String message) {
        super(message);
    }
}
