package com.systemdesign.lld.notifications;

class DeliveryException extends Exception {
    public DeliveryException(String message, Throwable cause) {
        super(message, cause);
    }
}

interface NotificationGateway {
    void send(Notification notification) throws DeliveryException;
}
