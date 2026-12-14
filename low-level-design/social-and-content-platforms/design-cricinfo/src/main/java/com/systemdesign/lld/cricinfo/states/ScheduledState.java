package com.systemdesign.lld.cricinfo.states;

public final class ScheduledState implements MatchState {
    public String name() {
        return "Scheduled";
    }

    public boolean allows(MatchState next) {
        return next instanceof LiveState;
    }
}
