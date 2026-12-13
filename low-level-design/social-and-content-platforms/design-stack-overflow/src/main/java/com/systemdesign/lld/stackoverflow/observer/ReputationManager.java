package com.systemdesign.lld.stackoverflow.observer;

import com.systemdesign.lld.stackoverflow.entities.Event;

import java.util.HashMap;
import java.util.Map;

public final class ReputationManager implements PostObserver {
    private final Map<String, Integer> scores = new HashMap<>();

    public synchronized void onEvent(Event e) {
        scores.merge(e.user(), e.delta(), Integer::sum);
    }

    public synchronized int points(String user) {
        return scores.getOrDefault(user, 0);
    }
}
