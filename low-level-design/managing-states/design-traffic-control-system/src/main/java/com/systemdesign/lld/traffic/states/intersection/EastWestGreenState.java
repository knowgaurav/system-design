package com.systemdesign.lld.traffic.states.intersection;

import com.systemdesign.lld.traffic.IntersectionController;

public record EastWestGreenState(int duration) {
    public void activate(IntersectionController c) {
        c.startGreen(false, duration);
    }
}
