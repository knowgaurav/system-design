package com.systemdesign.lld.cricinfo.states;

public interface MatchState {
    String name();

    boolean allows(MatchState next);
}
