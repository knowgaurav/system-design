package com.systemdesign.lld.chess;

import com.systemdesign.lld.chess.enums.Color;
import com.systemdesign.lld.chess.enums.PieceType;
import com.systemdesign.lld.chess.pieces.Piece;

public final class Board {
    private Board() {}

    public static boolean attacks(char[] position, int a, int b) {
        int dx = b % 8 - a % 8, dy = b / 8 - a / 8;
        int x = Math.abs(dx), y = Math.abs(dy);
        if (a == b) {
            return false;
        }
        Piece piece = Piece.of(position[a]);
        if (!piece.reaches(
                dx, dy, Character.isUpperCase(position[a]) ? Color.WHITE : Color.BLACK)) {
            return false;
        }
        if (piece.type() == PieceType.KNIGHT) {
            return true;
        }
        int stride = Integer.signum(dx) + 8 * Integer.signum(dy);
        for (int i = a + stride; i != b; i += stride) {
            if (position[i] != '.') {
                return false;
            }
        }
        return true;
    }
}
