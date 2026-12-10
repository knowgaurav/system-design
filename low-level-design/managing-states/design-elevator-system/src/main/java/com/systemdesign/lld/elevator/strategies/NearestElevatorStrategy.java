package com.systemdesign.lld.elevator.strategies;

public final class NearestElevatorStrategy implements DispatchStrategy {
    public int cost(int current, int destination, boolean idle) {
        return Math.abs(current - destination);
    }
}
