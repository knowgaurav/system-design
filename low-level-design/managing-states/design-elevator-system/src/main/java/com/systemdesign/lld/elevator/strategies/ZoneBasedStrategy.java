package com.systemdesign.lld.elevator.strategies;

public record ZoneBasedStrategy(int boundary, int penalty) implements DispatchStrategy {
    public int cost(int from, int to, boolean idle) {
        return Math.abs(from - to) + ((from < boundary) == (to < boundary) ? 0 : penalty);
    }
}
