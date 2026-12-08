package com.systemdesign.lld.chess;

public class ChessGameTest {
    public static void main(String[] args) throws Exception {
        if (!ChessGameTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var game = new Game(new Player("White", Color.WHITE), new Player("Black", Color.BLACK));
        game.makeMove(new Position(6, 4), new Position(4, 4));
        try {
            game.makeMove(new Position(6, 3), new Position(4, 3));
            throw new AssertionError("White moved twice");
        } catch (ChessException expected) {
            assert game.getMoveHistory().size() == 1;
        }
        System.out.println("Passed — Turn enforcement and move history");
    }
}
