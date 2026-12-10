package com.systemdesign.lld.traffic;

interface TrafficObserver {
    void update(int intersectionId, Direction direction, LightColor color);
}
