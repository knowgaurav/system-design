package com.systemdesign.lld.traffic.states.intersection;

public record YellowState(int ticks) {
    public YellowState {
        if (ticks < 1) {
            throw new IllegalArgumentException();
        }
    }

    public boolean complete(int elapsed) {
        return elapsed >= ticks;
    }
}
