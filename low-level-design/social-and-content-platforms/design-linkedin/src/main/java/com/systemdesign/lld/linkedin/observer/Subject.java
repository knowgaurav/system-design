package com.systemdesign.lld.linkedin.observer;

import com.systemdesign.lld.linkedin.models.Notification;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class Subject {
    private final List<NotificationObserver> listeners = new CopyOnWriteArrayList<>();

    public void observe(NotificationObserver o) {
        listeners.add(o);
    }

    public void send(Notification n) {
        listeners.forEach(o -> o.notify(n));
    }
}
