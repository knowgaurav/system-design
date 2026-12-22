package com.systemdesign.lld.ridehailing.states;

public final class CompletedState implements TripState {
    public String name() {
        return "Completed";
    }

    public boolean allows(TripState next) {
        return false;
    }
}
