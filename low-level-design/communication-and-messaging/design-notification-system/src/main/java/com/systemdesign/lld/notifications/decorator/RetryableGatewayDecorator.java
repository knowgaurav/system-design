package com.systemdesign.lld.notifications.decorator;

import com.systemdesign.lld.notifications.strategy.NotificationGateway;

import java.util.function.LongSupplier;

public record RetryableGatewayDecorator(
        NotificationGateway delegate, int attempts, LongSupplier remaining)
        implements NotificationGateway {
    public static long delay(int attempt) {
        return 1L << Math.min(attempt, 20);
    }

    public boolean deliver(String to, String text) {
        for (int i = 0; i < attempts && remaining.getAsLong() > 0; i++) {
            if (delegate.deliver(to, text)) {
                return true;
            }
        }
        return false;
    }
}
