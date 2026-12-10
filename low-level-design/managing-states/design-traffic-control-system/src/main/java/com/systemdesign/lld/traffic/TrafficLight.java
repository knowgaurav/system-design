package com.systemdesign.lld.traffic;

import com.systemdesign.lld.traffic.enums.LightColor;
import com.systemdesign.lld.traffic.states.light.RedState;
import com.systemdesign.lld.traffic.states.light.SignalState;

public final class TrafficLight {
    private SignalState state = new RedState();

    public synchronized LightColor advance() {
        state = state.next();
        return state.color();
    }

    public synchronized LightColor color() {
        return state.color();
    }
}
