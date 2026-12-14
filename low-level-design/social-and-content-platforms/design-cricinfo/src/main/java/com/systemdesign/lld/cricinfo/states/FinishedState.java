package com.systemdesign.lld.cricinfo.states;

public final class FinishedState implements MatchState {
    public String name() {
        return "Finished";
    }

    public boolean allows(MatchState next) {
        return false;
    }
}
