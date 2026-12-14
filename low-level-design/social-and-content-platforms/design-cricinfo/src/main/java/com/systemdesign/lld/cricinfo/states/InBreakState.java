package com.systemdesign.lld.cricinfo.states;

public final class InBreakState implements MatchState {
    public String name() {
        return "InBreak";
    }

    public boolean allows(MatchState next) {
        return next instanceof LiveState;
    }
}
