package com.systemdesign.lld.tictactoe.extensions;

import com.systemdesign.lld.tictactoe.entities.Board;
import com.systemdesign.lld.tictactoe.entities.Cell;
import com.systemdesign.lld.tictactoe.enums.Symbol;

import java.util.List;

@FunctionalInterface
public interface Opponent {
    Cell choose(Board board);

    Opponent TACTICAL =
            board -> {
                Symbol player = board.turn();
                for (Symbol target : List.of(player, player == Symbol.X ? Symbol.O : Symbol.X)) {
                    for (int r = 0; r < board.size(); r++) {
                        for (int c = 0; c < board.size(); c++) {
                            if (board.winsAt(target, r, c)) {
                                return new Cell(r, c);
                            }
                        }
                    }
                }
                for (int r = 0; r < board.size(); r++) {
                    for (int c = 0; c < board.size(); c++) {
                        if (board.at(r, c).isEmpty()) {
                            return new Cell(r, c);
                        }
                    }
                }
                throw new IllegalStateException("Board full");
            };
}
