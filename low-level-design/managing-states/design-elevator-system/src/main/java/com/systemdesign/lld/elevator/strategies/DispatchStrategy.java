package com.systemdesign.lld.elevator.strategies;

@FunctionalInterface
public interface DispatchStrategy {
    int cost(int current, int destination, boolean idle);

    DispatchStrategy NEAREST = (from, to, idle) -> Math.abs(from - to);
    DispatchStrategy IDLE_FIRST = (from, to, idle) -> (idle ? 0 : 10000) + Math.abs(from - to);
}
