package com.systemdesign.lld.ridehailing.states;

public interface TripState {
    String name();

    boolean allows(TripState next);
}
