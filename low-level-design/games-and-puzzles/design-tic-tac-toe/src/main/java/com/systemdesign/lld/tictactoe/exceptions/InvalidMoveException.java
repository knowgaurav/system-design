package com.systemdesign.lld.tictactoe;

class InvalidMoveException extends RuntimeException {
    public InvalidMoveException(String message) {
        super(message);
    }
}
