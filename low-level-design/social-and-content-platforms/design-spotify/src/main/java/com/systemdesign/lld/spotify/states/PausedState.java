package com.systemdesign.lld.spotify.states;

public final class PausedState implements PlayerState {
    public String name() {
        return "Paused";
    }

    public boolean allows(PlayerState next) {
        return next instanceof PlayingState || next instanceof StoppedState;
    }
}
