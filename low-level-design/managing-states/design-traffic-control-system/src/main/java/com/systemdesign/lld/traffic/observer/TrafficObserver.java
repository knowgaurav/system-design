package com.systemdesign.lld.traffic.observer;

import com.systemdesign.lld.traffic.TrafficControlSystem;

@FunctionalInterface
public interface TrafficObserver {
    void accept(TrafficControlSystem.Lights snapshot);
}
