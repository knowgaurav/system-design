package com.systemdesign.lld.notifications;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

class NotificationFactory {
    private static final Map<NotificationType, NotificationGateway> gatewayMap = new ConcurrentHashMap<>();

    public static NotificationGateway createGateway(NotificationType type) {

        return gatewayMap.computeIfAbsent(type, NotificationFactory::buildGateway);
    }

    private static NotificationGateway buildGateway(NotificationType type) {
        switch (type) {
            case EMAIL:
                return new EmailGateway();
            case SMS:
                return new SmsGateway();
            case PUSH:
                return new PushGateway();
            default:
                throw new IllegalArgumentException("Unsupported notification type: " + type);
        }
    }
}
