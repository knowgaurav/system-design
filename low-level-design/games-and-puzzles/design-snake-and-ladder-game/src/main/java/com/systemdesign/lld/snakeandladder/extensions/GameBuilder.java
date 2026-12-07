package com.systemdesign.lld.snakeandladder.extensions;

import com.systemdesign.lld.snakeandladder.Game;
import com.systemdesign.lld.snakeandladder.entities.Board;
import com.systemdesign.lld.snakeandladder.entities.Dice;
import com.systemdesign.lld.snakeandladder.entities.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.stream.IntStream;

public final class GameBuilder {

    private int finish = 100, dice = 1;
    private Placement placement = (size, rng) -> Map.of();
    private final Random random;

    public GameBuilder(Random random) {
        this.random = Objects.requireNonNull(random);
    }

    public GameBuilder size(int squares) {
        finish = squares;
        return this;
    }

    public GameBuilder dice(int count) {
        dice = count;
        return this;
    }

    public GameBuilder placement(Placement strategy) {
        placement = Objects.requireNonNull(strategy);
        return this;
    }

    public static Placement shuffled(int snakes, int ladders) {
        return (size, rng) -> {
            if (snakes < 0 || ladders < 0 || 2L * (snakes + (long) ladders) > size - 1) {
                throw new IllegalArgumentException("Not enough squares");
            }
            List<Integer> cells = new ArrayList<>(IntStream.range(1, size).boxed().toList());
            Collections.shuffle(cells, rng);
            Map<Integer, Integer> jumps = new HashMap<>();
            for (int i = 0; i < snakes + ladders; i++) {
                int a = cells.removeLast(), b = cells.removeLast();
                boolean up = i >= snakes;
                jumps.put(
                        up ? Math.min(a, b) : Math.max(a, b), up ? Math.max(a, b) : Math.min(a, b));
            }
            return jumps;
        };
    }

    public Game build(List<String> names) {
        Board board = new Board(finish, placement.jumps(finish, random), dice);
        return new Game(board, names, new Dice(board.dice(), random));
    }

    public Game players(Player... names) {
        return build(Arrays.stream(names).map(Player::name).toList());
    }
}
