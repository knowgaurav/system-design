package com.systemdesign.lld.ridehailing.states;

public final class RequestedState implements TripState {
    public String name() {
        return "Requested";
    }

    public boolean allows(TripState next) {
        return next instanceof AssignedState;
    }
}
