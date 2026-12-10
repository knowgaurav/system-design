package com.systemdesign.lld.traffic.states.light;

import com.systemdesign.lld.traffic.enums.LightColor;

public final class RedState implements SignalState {
    public LightColor color() {
        return LightColor.RED;
    }

    public SignalState next() {
        return new GreenState();
    }
}
