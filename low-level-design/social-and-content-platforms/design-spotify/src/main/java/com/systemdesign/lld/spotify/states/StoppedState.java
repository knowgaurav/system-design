package com.systemdesign.lld.spotify.states;

public final class StoppedState implements PlayerState {
    public String name() {
        return "Stopped";
    }

    public boolean allows(PlayerState next) {
        return next instanceof PlayingState;
    }
}
