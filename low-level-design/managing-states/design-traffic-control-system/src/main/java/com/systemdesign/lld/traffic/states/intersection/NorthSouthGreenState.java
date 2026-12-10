package com.systemdesign.lld.traffic.states.intersection;

import com.systemdesign.lld.traffic.IntersectionController;

public record NorthSouthGreenState(int duration) {
    public void activate(IntersectionController c) {
        c.startGreen(true, duration);
    }
}
