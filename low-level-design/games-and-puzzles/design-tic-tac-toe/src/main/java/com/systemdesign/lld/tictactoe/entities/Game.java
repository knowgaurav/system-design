package com.systemdesign.lld.tictactoe.entities;

import com.systemdesign.lld.tictactoe.enums.GameStatus;
import com.systemdesign.lld.tictactoe.enums.Symbol;
import com.systemdesign.lld.tictactoe.extensions.Opponent;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class Game {
    private Board board;
    private final Map<Symbol, Integer> scores = new EnumMap<>(Symbol.class);
    private int draws;
    private final Opponent opponent;

    public Game(int size) {
        this(size, Opponent.TACTICAL);
    }

    public Game(int size, Opponent opponent) {
        this.opponent = Objects.requireNonNull(opponent);
        board = new Board(size);
    }

    public synchronized void move(Symbol player, int row, int col) {
        if (board.turn() != player) {
            throw new IllegalStateException("Out of turn");
        }
        board.play(row, col);
        if (board.finished()) {
            if (board.winner().isEmpty()) {
                draws++;
            } else {
                scores.merge(player, 1, Integer::sum);
            }
        }
    }

    public synchronized void computer() {
        Cell square = opponent.choose(board.copy());
        move(board.turn(), square.row(), square.column());
    }

    public synchronized void rematch() {
        if (!board.finished()) {
            throw new IllegalStateException("Round still active");
        }
        board = new Board(board.size());
    }

    public synchronized int wins(Symbol player) {
        return scores.getOrDefault(player, 0);
    }

    public synchronized int draws() {
        return draws;
    }

    public synchronized Optional<Symbol> at(int row, int col) {
        return board.at(row, col);
    }

    public synchronized GameStatus status() {
        if (!board.finished()) {
            return GameStatus.PLAYING;
        }
        return board.winner()
                .map(m -> m == Symbol.X ? GameStatus.X_WON : GameStatus.O_WON)
                .orElse(GameStatus.DRAW);
    }

    public synchronized void move(Player player, Cell cell) {
        move(player.symbol(), cell.row(), cell.column());
    }
}
