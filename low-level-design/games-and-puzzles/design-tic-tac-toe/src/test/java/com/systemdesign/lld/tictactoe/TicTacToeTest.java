package com.systemdesign.lld.tictactoe;

public class TicTacToeTest {
    public static void main(String[] args) throws Exception {
        if (!TicTacToeTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var x = new Player("First", Symbol.X);
        var game = new Game(x, new Player("Second", Symbol.O), 3);
        game.makeMove(0, 0);
        game.makeMove(1, 0);
        game.makeMove(0, 1);
        game.makeMove(1, 1);
        game.makeMove(0, 2);
        assert game.getStatus() == GameStatus.WINNER_X;
        assert game.getWinner() == x;
        System.out.println("Passed — Winning row and terminal state");
    }
}
