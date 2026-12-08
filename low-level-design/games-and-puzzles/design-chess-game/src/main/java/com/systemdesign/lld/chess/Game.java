package com.systemdesign.lld.chess;

import com.systemdesign.lld.chess.enums.Color;
import com.systemdesign.lld.chess.enums.GameStatus;
import com.systemdesign.lld.chess.models.Move;
import com.systemdesign.lld.chess.models.Player;
import com.systemdesign.lld.chess.models.Position;

import java.util.BitSet;

/** Squares run from a1 (0) to h8 (63). Uppercase pieces are white. */
public final class Game {
    private char[] board = ("RNBQKBNRPPPPPPPP" + ".".repeat(32) + "pppppppprnbqkbnr").toCharArray();
    private final BitSet touched = new BitSet(64);
    private boolean white = true;
    private int enPassant = -1;

    private static int square(String name) {
        if (!name.matches("[a-h][1-8]")) {
            throw new IllegalArgumentException("Invalid square");
        }
        return new Position(name.charAt(0) - 'a', name.charAt(1) - '1').index();
    }

    public synchronized char pieceAt(String name) {
        return board[square(name)];
    }

    public synchronized void move(String from, String to) {
        move(from, to, 'Q');
    }

    public synchronized void move(String from, String to, char promotion) {
        int a = square(from), b = square(to);
        if ("QRBN".indexOf(promotion) < 0) {
            throw new IllegalArgumentException("Invalid promotion");
        }
        char[] next = simulate(a, b, promotion);
        if (next == null) {
            throw new IllegalArgumentException("Illegal move");
        }
        enPassant =
                Character.toUpperCase(board[a]) == 'P' && Math.abs(a - b) == 16 ? (a + b) / 2 : -1;
        touched.set(a);
        touched.set(b);
        board = next;
        white = !white;
    }

    public synchronized GameStatus status() {
        boolean check = inCheck(board);
        for (int a = 0; a < 64; a++) {
            if (board[a] == '.' || Character.isUpperCase(board[a]) != white) {
                continue;
            }
            for (int b = 0; b < 64; b++) {
                if (simulate(a, b, 'Q') != null) {
                    return check ? GameStatus.CHECK : GameStatus.PLAYING;
                }
            }
        }
        return check ? GameStatus.CHECKMATE : GameStatus.STALEMATE;
    }

    private char[] simulate(int a, int b, char promotion) {
        char moving = board[a], target = board[b];
        if (moving == '.'
                || Character.isUpperCase(moving) != white
                || (target != '.' && Character.isUpperCase(target) == white)
                || Character.toUpperCase(target) == 'K') {
            return null;
        }
        char[] next = board.clone();
        char kind = Character.toUpperCase(moving);
        int step = white ? 8 : -8;
        if (kind == 'P') {
            if (a % 8 == b % 8) {
                boolean doubleStep =
                        a / 8 == (white ? 1 : 6) && b - a == 2 * step && board[a + step] == '.';
                if (target != '.' || (b - a != step && !doubleStep)) {
                    return null;
                }
            } else {
                if (!Board.attacks(board, a, b)) {
                    return null;
                }
                if (target == '.') {
                    if (b != enPassant) {
                        return null;
                    }
                    next[b - step] = '.';
                }
            }
            if (b / 8 == 0 || b / 8 == 7) {
                moving = white ? promotion : Character.toLowerCase(promotion);
            }
        } else if (kind == 'K' && Math.abs(a - b) == 2) {
            int direction = Integer.signum(b - a);
            int rook = direction > 0 ? a + 3 : a - 4;
            if (a != (white ? 4 : 60)
                    || touched.get(a)
                    || touched.get(rook)
                    || board[rook] != (white ? 'R' : 'r')
                    || inCheck(board)) {
                return null;
            }
            for (int i = a + direction; i != rook; i += direction) {
                if (board[i] != '.') {
                    return null;
                }
            }
            next[a] = '.';
            next[a + direction] = moving;
            if (inCheck(next)) {
                return null;
            }
            next[a + direction] = board[rook];
            next[rook] = '.';
        } else if (!Board.attacks(board, a, b)) {
            return null;
        }
        next[a] = '.';
        next[b] = moving;
        return inCheck(next) ? null : next;
    }

    private boolean inCheck(char[] position) {
        int king = 0;
        while (position[king] != (white ? 'K' : 'k')) {
            king++;
        }
        for (int i = 0; i < 64; i++) {
            if (position[i] != '.'
                    && Character.isUpperCase(position[i]) != white
                    && Board.attacks(position, i, king)) {
                return true;
            }
        }
        return false;
    }

    public synchronized Game copy() {
        var copy = new Game();
        copy.board = board.clone();
        copy.touched.or(touched);
        copy.enPassant = enPassant;
        copy.white = white;
        return copy;
    }

    public synchronized boolean whiteToMove() {
        return white;
    }

    public synchronized void move(Player player, Move move) {
        if ((player.color() == Color.WHITE) != white) {
            throw new ChessException("Out of turn");
        }
        move(move.from(), move.to(), move.promotion());
    }
}
