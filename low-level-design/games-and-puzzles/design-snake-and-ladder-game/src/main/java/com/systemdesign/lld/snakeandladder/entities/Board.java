package com.systemdesign.lld.snakeandladder.entities;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Players start off the board at zero. Each roll triggers at most one jump. */
public record Board(int finish, Map<Integer, Integer> jumps, int dice) {
    public Board(int finish, Map<Integer, Integer> jumps) {
        this(finish, jumps, 1);
    }

    public Board {
        if (dice < 1 || dice > 100) {
            throw new IllegalArgumentException("Invalid dice count");
        }
        jumps = Map.copyOf(jumps);
        if (finish < 2) {
            throw new IllegalArgumentException("Board too small");
        }
        jumps.forEach(
                (from, to) -> {
                    if (from < 1 || from >= finish || to < 1 || to > finish || from.equals(to)) {
                        throw new IllegalArgumentException("Invalid jump");
                    }
                });
    }

    public int advance(int start, int roll) {
        if (start < 0 || start >= finish || roll < dice || roll > 6 * dice) {
            throw new IllegalArgumentException("Invalid move");
        }
        if (roll > finish - start) {
            return start;
        }
        return jumps.getOrDefault(start + roll, start + roll);
    }

    public static Board of(int end, int dice, List<BoardEntity> elements) {
        return new Board(
                end,
                elements.stream().collect(Collectors.toMap(BoardEntity::from, BoardEntity::to)),
                dice);
    }
}
