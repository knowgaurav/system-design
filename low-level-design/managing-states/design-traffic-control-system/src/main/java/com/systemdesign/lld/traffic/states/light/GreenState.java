package com.systemdesign.lld.traffic.states.light;

import com.systemdesign.lld.traffic.enums.LightColor;

public final class GreenState implements SignalState {
    public LightColor color() {
        return LightColor.GREEN;
    }

    public SignalState next() {
        return new YellowState();
    }
}
