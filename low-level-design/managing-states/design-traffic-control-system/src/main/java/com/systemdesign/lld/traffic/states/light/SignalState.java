package com.systemdesign.lld.traffic.states.light;

import com.systemdesign.lld.traffic.enums.LightColor;

public interface SignalState {
    LightColor color();

    SignalState next();
}
