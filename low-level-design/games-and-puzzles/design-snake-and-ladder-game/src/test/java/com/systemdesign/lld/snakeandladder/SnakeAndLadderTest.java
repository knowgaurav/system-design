package com.systemdesign.lld.snakeandladder;

import java.util.*;

public class SnakeAndLadderTest {
    public static void main(String[] args) throws Exception {
        if (!SnakeAndLadderTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var board = new Board(20, List.of(new Ladder(2, 10), new Snake(10, 4)));
        assert board.getFinalPosition(2) == 10;
        assert board.getFinalPosition(10) == 4;
        assert board.getFinalPosition(9) == 9;
        System.out.println("Passed — Single jump and plain square");
    }
}
