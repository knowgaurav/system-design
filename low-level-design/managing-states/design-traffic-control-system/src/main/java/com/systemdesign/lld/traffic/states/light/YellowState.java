package com.systemdesign.lld.traffic.states.light;

import com.systemdesign.lld.traffic.enums.LightColor;

public final class YellowState implements SignalState {
    public LightColor color() {
        return LightColor.YELLOW;
    }

    public SignalState next() {
        return new RedState();
    }
}
