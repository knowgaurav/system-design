package com.systemdesign.lld.tictactoe;

import com.systemdesign.lld.tictactoe.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.tictactoe.entities.Board;
import com.systemdesign.lld.tictactoe.entities.Game;
import com.systemdesign.lld.tictactoe.enums.Symbol;

public final class TicTacToeTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("diagonalWin", TicTacToeTest::diagonalWin);
        run("invalidMovesPreserveTurn", TicTacToeTest::invalidMovesPreserveTurn);
        run("draw", TicTacToeTest::draw);
        run("secondPlayerWins", TicTacToeTest::secondPlayerWins);
        run("blocksThreat", TicTacToeTest::blocksThreat);
        run("keepsScore", TicTacToeTest::keepsScore);
        run("oneMovePerTurn", ConcurrencyDemo::oneMovePerTurn);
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

    private static void diagonalWin() {
        var game = new Board(3);
        game.play(0, 2);
        game.play(0, 0);
        game.play(1, 1);
        game.play(1, 0);
        game.play(2, 0);
        if (!(game.winner().orElseThrow() == Symbol.X)) {
            throw new AssertionError("game.winner().orElseThrow()==Symbol.X");
        }
        assertThrows(IllegalStateException.class, () -> game.play(2, 1));
    }

    private static void invalidMovesPreserveTurn() {
        var game = new Board(3);
        game.play(0, 0);
        assertThrows(IllegalArgumentException.class, () -> game.play(0, 0));
        assertThrows(IllegalArgumentException.class, () -> game.play(3, 0));
        if (!(game.turn() == Symbol.O)) {
            throw new AssertionError("game.turn()==Symbol.O");
        }
    }

    private static void draw() {
        var game = new Board(3);
        for (int cell : new int[] {0, 1, 2, 4, 3, 5, 7, 6, 8}) {
            game.play(cell / 3, cell % 3);
        }
        if (!(game.finished() && game.winner().isEmpty())) {
            throw new AssertionError("game.finished()&&game.winner().isEmpty()");
        }
    }

    private static void secondPlayerWins() {
        var game = new Board(3);
        for (int cell : new int[] {0, 1, 2, 4, 6, 7}) {
            game.play(cell / 3, cell % 3);
        }
        if (!(game.winner().orElseThrow() == Symbol.O)) {
            throw new AssertionError("game.winner().orElseThrow()==Symbol.O");
        }
        assertThrows(IllegalArgumentException.class, () -> new Board(0));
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

    private static void blocksThreat() {
        var m = new Game(3);
        m.move(Symbol.X, 1, 0);
        m.move(Symbol.O, 0, 0);
        m.move(Symbol.X, 1, 1);
        m.computer();
        check(m.at(1, 2).orElseThrow() == Symbol.O, "m.at(1,2).orElseThrow()==Symbol.O");
    }

    private static void keepsScore() {
        var m = new Game(2);
        m.computer();
        m.computer();
        m.computer();
        m.rematch();
        check(
                m.wins(Symbol.X) == 1 && m.at(0, 0).isEmpty(),
                "m.wins(Symbol.X)==1&&m.at(0,0).isEmpty()");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
