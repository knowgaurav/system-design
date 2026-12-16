package com.systemdesign.lld.notifications;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

class NotificationService {
    private static final int MAX_ATTEMPTS = 3;
    private static final long RETRY_DELAY_MS = 1000;

    private final ExecutorService executor;
    private final Map<NotificationType, NotificationGateway> retryableGateways = new ConcurrentHashMap<>();

    public NotificationService(int poolSize) {
        this.executor = Executors.newFixedThreadPool(poolSize);
    }

    private NotificationGateway gatewayFor(NotificationType type) {

        return retryableGateways.computeIfAbsent(type,
                t -> new RetryableGatewayDecorator(NotificationFactory.createGateway(t), MAX_ATTEMPTS, RETRY_DELAY_MS));
    }

    public void sendNotification(Notification notification) {
        executor.submit(() -> {
            try {
                gatewayFor(notification.getType()).send(notification);
            } catch (Exception e) {
                System.out.println("Exception while sending notification: " + e);
            }
        });
    }

    public void shutdown() {
        executor.shutdown();
        try {

            if (!executor.awaitTermination(60, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
