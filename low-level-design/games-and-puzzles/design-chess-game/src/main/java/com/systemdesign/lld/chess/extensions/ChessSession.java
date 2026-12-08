package com.systemdesign.lld.chess.extensions;

import com.systemdesign.lld.chess.Game;
import com.systemdesign.lld.chess.models.Move;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import java.util.function.LongSupplier;

public final class ChessSession {
    private record Snapshot(Game game, long white, long black, String move) {}

    private final Deque<Snapshot> past = new ArrayDeque<>(), future = new ArrayDeque<>();
    private final LongSupplier ticker;
    private long started;
    private Snapshot state;
    private final TimeControl control;

    public ChessSession(Duration budget, LongSupplier ticker) {
        this(budget, ticker, TimeControl.SUDDEN_DEATH);
    }

    public ChessSession(Duration budget, LongSupplier ticker, TimeControl control) {
        this.control = Objects.requireNonNull(control);
        if (!budget.isPositive()) {
            throw new IllegalArgumentException("Invalid clock");
        }
        this.ticker = ticker;
        started = ticker.getAsLong();
        state = new Snapshot(new Game(), budget.toNanos(), budget.toNanos(), "");
    }

    private long left(boolean white, long now) {
        long base = white ? state.white : state.black;
        return white == state.game.whiteToMove() ? Math.max(0, base - (now - started)) : base;
    }

    public synchronized Duration remaining(boolean white) {
        return Duration.ofNanos(left(white, ticker.getAsLong()));
    }

    public synchronized void play(String notation) {
        if (!notation.matches("[a-h][1-8][a-h][1-8][qrbn]?")) {
            throw new IllegalArgumentException("Expected a move like e2e4");
        }
        long now = ticker.getAsLong();
        if (left(state.game.whiteToMove(), now) == 0) {
            throw new IllegalStateException("Time expired");
        }
        var next = state.game.copy();
        Move move = Move.parse(notation);
        String from = move.from(), to = move.to();
        boolean promotes =
                Character.toUpperCase(next.pieceAt(from)) == 'P'
                        && (to.endsWith("8") || to.endsWith("1"));
        if (!promotes && notation.length() == 5) {
            throw new IllegalArgumentException("Unexpected promotion");
        }
        next.move(from, to, move.promotion());
        long w = left(true, now), b = left(false, now);
        if (state.game.whiteToMove()) {
            w = control.afterMove(w);
        } else {
            b = control.afterMove(b);
        }
        past.push(state);
        future.clear();
        state = new Snapshot(next, w, b, notation);
        started = now;
    }

    private void restore(Deque<Snapshot> source, Deque<Snapshot> destination) {
        if (source.isEmpty()) {
            throw new IllegalStateException("No move");
        }
        destination.push(state);
        state = source.pop();
        started = ticker.getAsLong();
    }

    public synchronized void undo() {
        restore(past, future);
    }

    public synchronized void redo() {
        restore(future, past);
    }

    public synchronized String lastMove() {
        return state.move;
    }

    public synchronized Game position() {
        return state.game.copy();
    }
}
