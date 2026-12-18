package com.systemdesign.lld.shoppingcart.exceptions;

public final class CartException extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;

    public CartException(String message) {
        super(message);
    }
}
