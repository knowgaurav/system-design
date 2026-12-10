package com.systemdesign.lld.traffic.observer;

import com.systemdesign.lld.traffic.TrafficControlSystem;
import com.systemdesign.lld.traffic.enums.LightColor;

public final class CentralMonitor implements TrafficObserver {
    private volatile TrafficControlSystem.Lights last;

    public void accept(TrafficControlSystem.Lights state) {
        if (state.north() != LightColor.RED && state.east() != LightColor.RED) {
            throw new IllegalStateException("Conflicting lights");
        }
        last = state;
    }

    public TrafficControlSystem.Lights last() {
        return last;
    }
}
