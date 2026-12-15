package com.systemdesign.lld.linkedin.observer;

import com.systemdesign.lld.linkedin.models.Notification;

@FunctionalInterface
public interface NotificationObserver {
    void notify(Notification event);
}
