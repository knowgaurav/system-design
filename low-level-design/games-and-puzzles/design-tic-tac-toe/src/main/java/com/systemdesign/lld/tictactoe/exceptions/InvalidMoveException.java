package com.systemdesign.lld.tictactoe.exceptions;

public final class InvalidMoveException extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;

    public InvalidMoveException(String message) {
        super(message);
    }
}
