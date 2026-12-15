package com.systemdesign.lld.linkedin;

import java.util.ArrayList;
import java.util.List;

abstract class Subject {
    private final List<NotificationObserver> observers = new ArrayList<>();

    public void addObserver(NotificationObserver observer) {
        if (!observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void removeObserver(NotificationObserver observer) {
        observers.remove(observer);
    }

    public void notifyObservers(Notification notification) {
        notifyObservers(notification, null);
    }

    public void notifyObservers(Notification notification, NotificationObserver excluded) {
        for (NotificationObserver observer : observers) {
            if (observer != excluded) {
                observer.update(notification);
            }
        }
    }
}
