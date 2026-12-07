package com.systemdesign.lld.tictactoe.entities;

import com.systemdesign.lld.tictactoe.enums.Symbol;
import com.systemdesign.lld.tictactoe.exceptions.InvalidMoveException;

public record Player(String name, Symbol symbol) {
    public Player {
        if (name.isBlank() || symbol == null) {
            throw new InvalidMoveException("Invalid player");
        }
    }
}
