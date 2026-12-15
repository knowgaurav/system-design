package com.systemdesign.lld.spotify.states;

public interface PlayerState {
    String name();

    boolean allows(PlayerState next);
}
