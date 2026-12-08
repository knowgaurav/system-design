package com.systemdesign.lld.chess.pieces;

import com.systemdesign.lld.chess.enums.Color;
import com.systemdesign.lld.chess.enums.PieceType;

public final class Knight implements Piece {
    public PieceType type() {
        return PieceType.KNIGHT;
    }

    public boolean reaches(int dx, int dy, Color color) {
        int x = Math.abs(dx), y = Math.abs(dy);
        return x + y > 0 && (x * y == 2);
    }
}
