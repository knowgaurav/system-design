package com.systemdesign.lld.spotify.states;

public final class PlayingState implements PlayerState {
    public String name() {
        return "Playing";
    }

    public boolean allows(PlayerState next) {
        return next instanceof PausedState || next instanceof StoppedState;
    }
}
