package com.systemdesign.lld.splitwise.exceptions;

public final class GroupNotFoundException extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;

    public GroupNotFoundException(String message) {
        super(message);
    }
}
