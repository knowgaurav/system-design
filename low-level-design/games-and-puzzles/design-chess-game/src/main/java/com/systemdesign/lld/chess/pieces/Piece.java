package com.systemdesign.lld.chess.pieces;

import com.systemdesign.lld.chess.ChessException;
import com.systemdesign.lld.chess.enums.Color;
import com.systemdesign.lld.chess.enums.PieceType;

public interface Piece {
    PieceType type();

    boolean reaches(int dx, int dy, Color color);

    static Piece of(char code) {
        return switch (Character.toUpperCase(code)) {
            case 'B' -> new Bishop();
            case 'K' -> new King();
            case 'R' -> new Rook();
            case 'P' -> new Pawn();
            case 'N' -> new Knight();
            case 'Q' -> new Queen();
            default -> throw new ChessException("Invalid piece");
        };
    }
}
