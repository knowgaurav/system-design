package com.systemdesign.lld.snakeandladder;

import com.systemdesign.lld.snakeandladder.entities.Board;
import com.systemdesign.lld.snakeandladder.enums.GameStatus;
import com.systemdesign.lld.snakeandladder.extensions.Turn;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.IntSupplier;

/**
 * Rotate through a list of players and return a record of each roll, starting square and
 * destination.
 */
public final class Game {
    private final List<String> players;
    private final Board board;
    private final IntSupplier die;
    private final Map<String, Integer> positions = new HashMap<>();
    private int next;
    private String winner;

    public Game(Board board, List<String> players, IntSupplier die) {
        this.players = List.copyOf(players);
        if (players.size() < 2 || new HashSet<>(players).size() != players.size()) {
            throw new IllegalArgumentException("Choose distinct players");
        }
        this.board = Objects.requireNonNull(board);
        this.die = Objects.requireNonNull(die);
    }

    public synchronized Turn play() {
        if (winner != null) {
            throw new IllegalStateException("Game over");
        }
        String player = players.get(next);
        int start = positions.getOrDefault(player, 0);
        int roll = die.getAsInt();
        int end = board.advance(start, roll);
        positions.put(player, end);
        if (end == board.finish()) {
            winner = player;
        }
        next = (next + 1) % players.size();
        return new Turn(player, start, roll, end);
    }

    public synchronized Optional<String> winner() {
        return Optional.ofNullable(winner);
    }

    public synchronized GameStatus status() {
        return winner == null ? GameStatus.PLAYING : GameStatus.FINISHED;
    }
}
