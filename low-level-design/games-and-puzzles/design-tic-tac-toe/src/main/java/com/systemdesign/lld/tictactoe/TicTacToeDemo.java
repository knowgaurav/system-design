package com.systemdesign.lld.tictactoe;

import com.systemdesign.lld.tictactoe.entities.Game;
import com.systemdesign.lld.tictactoe.enums.Symbol;

public final class TicTacToeDemo {
    public static void main(String[] args) throws Exception {
        var match = new Game(2);
        match.move(Symbol.X, 0, 0);
        match.computer();
        match.computer();
        System.out.println("X wins after round one = " + match.wins(Symbol.X));
        match.rematch();
        System.out.println("Score after reset = " + match.wins(Symbol.X));

        System.out.println(match.status());
    }
}
