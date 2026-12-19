package com.systemdesign.lld.amazon;

class OutOfStockException extends RuntimeException {
    public OutOfStockException(String message) {
        super(message);
    }
}
