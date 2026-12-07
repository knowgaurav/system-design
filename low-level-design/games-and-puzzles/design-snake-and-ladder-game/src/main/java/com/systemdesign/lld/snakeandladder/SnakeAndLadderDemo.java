package com.systemdesign.lld.snakeandladder;

import com.systemdesign.lld.snakeandladder.entities.Board;
import com.systemdesign.lld.snakeandladder.entities.Ladder;
import com.systemdesign.lld.snakeandladder.entities.Snake;
import com.systemdesign.lld.snakeandladder.extensions.GameBuilder;

import java.util.List;
import java.util.Random;

public final class SnakeAndLadderDemo {
    public static void main(String[] args) throws Exception {
        var game =
                new GameBuilder(new Random(42))
                        .size(40)
                        .dice(2)
                        .placement(GameBuilder.shuffled(3, 4))
                        .build(List.of("Rae", "Jay"));
        for (int i = 0; i < 4; i++) {
            System.out.println(game.play());
        }

        System.out.println(
                Board.of(20, 1, List.of(new Snake(14, 3), new Ladder(2, 12))).advance(0, 2));
    }
}
