package com.systemdesign.lld.chess.models;

import com.systemdesign.lld.chess.ChessException;

public record Position(int file, int rank) {
    public Position {
        if (file < 0 || file > 7 || rank < 0 || rank > 7) {
            throw new ChessException("Invalid position");
        }
    }

    public int index() {
        return rank * 8 + file;
    }

    public static Position at(int index) {
        return new Position(index % 8, index / 8);
    }
}
