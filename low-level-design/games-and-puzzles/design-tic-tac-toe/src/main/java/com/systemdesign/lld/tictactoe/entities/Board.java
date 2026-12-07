package com.systemdesign.lld.tictactoe.entities;

import com.systemdesign.lld.tictactoe.enums.Symbol;
import com.systemdesign.lld.tictactoe.exceptions.InvalidMoveException;

import java.util.Optional;

/** Two players alternate on a square board. A win requires a complete line. */
public final class Board {
    private final Symbol[][] board;
    private final int[] rows, columns;
    private int diagonal, reverse, moves;
    private Symbol winner;

    public Board(int size) {
        if (size < 1) {
            throw new IllegalArgumentException("Invalid board size");
        }
        board = new Symbol[size][size];
        rows = new int[size];
        columns = new int[size];
    }

    public synchronized Symbol turn() {
        if (finished()) {
            throw new IllegalStateException("Game over");
        }
        return moves % 2 == 0 ? Symbol.X : Symbol.O;
    }

    public synchronized void play(int row, int col) {
        Symbol mark = turn();
        int n = board.length;
        if (row < 0 || col < 0 || row >= n || col >= n || board[row][col] != null) {
            throw new InvalidMoveException("Choose an empty square");
        }
        board[row][col] = mark;
        moves++;
        // Signed counts let either player win in constant time.
        int delta = mark == Symbol.X ? 1 : -1;
        rows[row] += delta;
        columns[col] += delta;
        if (row == col) {
            diagonal += delta;
        }
        if (row + col == n - 1) {
            reverse += delta;
        }
        if (Math.abs(rows[row]) == n
                || Math.abs(columns[col]) == n
                || Math.abs(diagonal) == n
                || Math.abs(reverse) == n) {
            winner = mark;
        }
    }

    public synchronized Optional<Symbol> winner() {
        return Optional.ofNullable(winner);
    }

    public synchronized boolean finished() {
        return winner != null || moves == board.length * board.length;
    }

    public synchronized Optional<Symbol> at(int row, int col) {
        return Optional.ofNullable(board[row][col]);
    }

    public int size() {
        return board.length;
    }

    public synchronized boolean winsAt(Symbol mark, int row, int col) {
        if (board[row][col] != null) {
            return false;
        }
        int target = (mark == Symbol.X ? 1 : -1) * (size() - 1);
        return rows[row] == target
                || columns[col] == target
                || (row == col && diagonal == target)
                || (row + col == size() - 1 && reverse == target);
    }

    public synchronized Board copy() {
        var next = new Board(size());
        for (int r = 0; r < size(); r++) {
            System.arraycopy(board[r], 0, next.board[r], 0, size());
        }
        System.arraycopy(rows, 0, next.rows, 0, size());
        System.arraycopy(columns, 0, next.columns, 0, size());
        next.diagonal = diagonal;
        next.reverse = reverse;
        next.moves = moves;
        next.winner = winner;
        return next;
    }
}
