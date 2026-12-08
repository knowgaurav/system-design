package com.systemdesign.lld.chess;

import com.systemdesign.lld.chess.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.chess.enums.GameStatus;
import com.systemdesign.lld.chess.extensions.ChessSession;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

public final class ChessGameTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("foolsMate", ChessGameTest::foolsMate);
        run("castling", ChessGameTest::castling);
        run("enPassant", ChessGameTest::enPassant);
        run("underpromotion", ChessGameTest::underpromotion);
        run("branchAndClock", ChessGameTest::branchAndClock);
        run("undoEnPassant", ChessGameTest::undoEnPassant);
        run("parallelSessions", ConcurrencyDemo::parallelSessions);
        System.out.printf("Results: %d passed, %d failed%n", passed, failed);
        if (failed != 0) {
            throw new AssertionError(failed + " test(s) failed");
        }
    }

    private static void run(String name, Runnable test) {
        try {
            test.run();
            passed++;
            System.out.println("  [PASS] " + name);
        } catch (AssertionError | RuntimeException failure) {
            failed++;
            System.err.println("  [FAIL] " + name);
            failure.printStackTrace();
        }
    }

    private static void foolsMate() {
        var game = new Game();
        game.move("f2", "f3");
        game.move("e7", "e5");
        game.move("g2", "g4");
        game.move("d8", "h4");
        if (!(game.status() == GameStatus.CHECKMATE)) {
            throw new AssertionError("game.status()==GameStatus.CHECKMATE");
        }
        assertThrows(IllegalArgumentException.class, () -> game.move("a2", "a3"));
    }

    private static void castling() {
        var game = new Game();
        assertThrows(IllegalArgumentException.class, () -> game.move("e1", "g1"));
        assertThrows(IllegalArgumentException.class, () -> game.move("a8", "a6"));
        game.move("e2", "e4");
        game.move("e7", "e5");
        game.move("g1", "f3");
        game.move("b8", "c6");
        game.move("f1", "c4");
        game.move("f8", "c5");
        game.move("e1", "g1");
        if (!(game.pieceAt("g1") == 'K' && game.pieceAt("f1") == 'R')) {
            throw new AssertionError("game.pieceAt(\"g1\")=='K'&&game.pieceAt(\"f1\")=='R'");
        }
    }

    private static void enPassant() {
        var game = new Game();
        game.move("e2", "e4");
        game.move("a7", "a6");
        game.move("e4", "e5");
        game.move("d7", "d5");
        game.move("e5", "d6");
        if (!(game.pieceAt("d5") == '.' && game.pieceAt("d6") == 'P')) {
            throw new AssertionError("game.pieceAt(\"d5\")=='.'&&game.pieceAt(\"d6\")=='P'");
        }
    }

    private static void underpromotion() {
        var game = new Game();
        game.move("a2", "a4");
        game.move("h7", "h5");
        game.move("a4", "a5");
        game.move("h5", "h4");
        game.move("a5", "a6");
        game.move("h4", "h3");
        game.move("a6", "b7");
        game.move("h3", "g2");
        game.move("b7", "a8", 'N');
        if (!(game.pieceAt("a8") == 'N')) {
            throw new AssertionError("game.pieceAt(\"a8\")=='N'");
        }
    }

    private static void assertThrows(Class<? extends RuntimeException> type, Runnable operation) {
        try {
            operation.run();
        } catch (RuntimeException error) {
            if (type.isInstance(error)) {
                return;
            }
            throw new AssertionError("Expected " + type.getSimpleName(), error);
        }
        throw new AssertionError("Expected " + type.getSimpleName());
    }

    private static void branchAndClock() {
        var time = new AtomicLong();
        var session = new ChessSession(Duration.ofNanos(10), time::get);
        time.set(4);
        session.play("e2e4");
        check(session.remaining(true).toNanos() == 6, "session.remaining(true).toNanos()==6");
        session.undo();
        session.redo();
        session.undo();
        session.play("d2d4");
        assertThrows(IllegalStateException.class, () -> session.redo());
        time.set(14);
        assertThrows(IllegalStateException.class, () -> session.play("d7d5"));
    }

    private static void undoEnPassant() {
        var session = new ChessSession(Duration.ofSeconds(1), () -> 0L);
        for (String move : List.of("e2e4", "a7a6", "e4e5", "d7d5", "e5d6")) {
            session.play(move);
        }
        session.undo();
        session.play("e5d6");
        check(session.position().pieceAt("d5") == '.', "session.position().pieceAt(\"d5\")=='.'");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
