package com.systemdesign.lld.stackoverflow.observer;

import com.systemdesign.lld.stackoverflow.entities.Event;

@FunctionalInterface
public interface PostObserver {
    void onEvent(Event event);
}
