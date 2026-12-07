package com.systemdesign.lld.snakeandladder;

import com.systemdesign.lld.snakeandladder.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.snakeandladder.entities.Board;
import com.systemdesign.lld.snakeandladder.extensions.GameBuilder;
import com.systemdesign.lld.snakeandladder.extensions.Turn;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.Random;

public final class SnakeAndLadderTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("exactFinish", SnakeAndLadderTest::exactFinish);
        run("invalidJump", SnakeAndLadderTest::invalidJump);
        run("oneJumpPerRoll", SnakeAndLadderTest::oneJumpPerRoll);
        run("multipleDice", SnakeAndLadderTest::multipleDice);
        run("boundedPlacement", SnakeAndLadderTest::boundedPlacement);
        run("parallelTurns", ConcurrencyDemo::parallelTurns);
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

    private static void exactFinish() {
        var rolls = new ArrayDeque<>(List.of(2, 4, 5, 3, 2));
        var game = new Game(new Board(10, Map.of(2, 8, 7, 1)), List.of("A", "B"), rolls::remove);
        if (!(game.play().equals(new Turn("A", 0, 2, 8)))) {
            throw new AssertionError("game.play().equals(new Turn(\"A\",0,2,8))");
        }
        if (!(game.play().to() == 4)) {
            throw new AssertionError("game.play().to()==4");
        }
        if (!(game.play().to() == 8)) {
            throw new AssertionError("game.play().to()==8");
        }
        if (!(game.play().to() == 1)) {
            throw new AssertionError("game.play().to()==1");
        }
        game.play();
        if (!(game.winner().orElseThrow().equals("A"))) {
            throw new AssertionError("game.winner().orElseThrow().equals(\"A\")");
        }
        assertThrows(IllegalStateException.class, () -> game.play());
    }

    private static void invalidJump() {
        assertThrows(IllegalArgumentException.class, () -> new Board(10, Map.of(10, 3)));
        assertThrows(IllegalArgumentException.class, () -> new Board(10, Map.of(4, 11)));
    }

    private static void oneJumpPerRoll() {
        var board = new Board(12, Map.of(2, 8, 8, 2));
        if (!(board.advance(0, 2) == 8)) {
            throw new AssertionError("board.advance(0,2)==8");
        }
        if (!(board.advance(6, 2) == 2)) {
            throw new AssertionError("board.advance(6,2)==2");
        }
        assertThrows(IllegalArgumentException.class, () -> board.advance(0, 7));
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

    private static void multipleDice() {
        var board = new Board(30, Map.of(12, 25), 2);
        check(board.advance(0, 12) == 25, "board.advance(0,12)==25");
        assertThrows(IllegalArgumentException.class, () -> board.advance(0, 1));
    }

    private static void boundedPlacement() {
        var jumps = GameBuilder.shuffled(2, 3).jumps(12, new Random(1));
        check(
                jumps.size() == 5
                        && jumps.entrySet().stream().filter(e -> e.getKey() > e.getValue()).count()
                                == 2,
                "jumps.size()==5&&jumps.entrySet().stream().filter(e->e.getKey()>e.getValue()).count()==2");
        assertThrows(
                IllegalArgumentException.class,
                () -> GameBuilder.shuffled(3, 4).jumps(12, new Random(1)));
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
