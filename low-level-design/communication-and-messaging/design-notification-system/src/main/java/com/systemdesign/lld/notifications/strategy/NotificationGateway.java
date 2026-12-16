package com.systemdesign.lld.notifications.strategy;

@FunctionalInterface
public interface NotificationGateway {
    boolean deliver(String recipient, String message);
}
