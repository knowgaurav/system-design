package com.systemdesign.lld.ridehailing.observer;

import com.systemdesign.lld.ridehailing.models.Trip;

@FunctionalInterface
public interface TripObserver {
    void onEvent(Trip event);
}
