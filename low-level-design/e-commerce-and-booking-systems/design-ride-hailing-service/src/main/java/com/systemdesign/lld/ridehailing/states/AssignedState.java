package com.systemdesign.lld.ridehailing.states;

public final class AssignedState implements TripState {
    public String name() {
        return "Assigned";
    }

    public boolean allows(TripState next) {
        return next instanceof InProgressState;
    }
}
