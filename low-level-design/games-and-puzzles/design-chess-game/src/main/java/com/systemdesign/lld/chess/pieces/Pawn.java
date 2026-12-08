package com.systemdesign.lld.chess.pieces;

import com.systemdesign.lld.chess.enums.Color;
import com.systemdesign.lld.chess.enums.PieceType;

public final class Pawn implements Piece {
    public PieceType type() {
        return PieceType.PAWN;
    }

    public boolean reaches(int dx, int dy, Color color) {
        int x = Math.abs(dx), y = Math.abs(dy);
        return x + y > 0 && (x == 1 && dy == (color == Color.WHITE ? 1 : -1));
    }
}
