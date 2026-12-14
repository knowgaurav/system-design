package com.systemdesign.lld.cricinfo.states;

public final class LiveState implements MatchState {
    public String name() {
        return "Live";
    }

    public boolean allows(MatchState next) {
        return next instanceof InBreakState || next instanceof FinishedState;
    }
}
