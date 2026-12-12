package com.systemdesign.lld.inventory.exceptions;

public final class InventoryException extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;

    public InventoryException(String message) {
        super(message);
    }
}
