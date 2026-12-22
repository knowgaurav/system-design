package com.systemdesign.lld.ridehailing.states;

public final class InProgressState implements TripState {
    public String name() {
        return "InProgress";
    }

    public boolean allows(TripState next) {
        return next instanceof CompletedState;
    }
}
