package com.systemdesign.lld.notifications;

import com.systemdesign.lld.notifications.strategy.NotificationGateway;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Tries the recipient's preferred channels in order until one succeeds. */
public final class NotificationService {
    private record Notice(String recipient, String message) {}

    private final Map<String, NotificationGateway> channels = new HashMap<>();
    private final Map<String, List<String>> preferences = new HashMap<>();
    private final Map<String, Notice> sent = new HashMap<>();

    public synchronized void register(String name, NotificationGateway channel) {
        channels.put(name, Objects.requireNonNull(channel));
    }

    public synchronized void prefer(String user, List<String> order) {
        if (!channels.keySet().containsAll(order)) {
            throw new IllegalArgumentException("Unknown channel");
        }
        preferences.put(user, List.copyOf(order));
    }

    public synchronized boolean send(String id, String user, String message) {
        if (id.isBlank() || user.isBlank() || message.isBlank()) {
            throw new IllegalArgumentException("Incomplete notification");
        }
        Notice notice = new Notice(user, message);
        if (sent.containsKey(id)) {
            if (!sent.get(id).equals(notice)) {
                throw new IllegalArgumentException("Conflicting notification id");
            }
            return true;
        }
        for (String name : preferences.getOrDefault(user, List.of())) {
            if (channels.get(name).deliver(user, message)) {
                sent.put(id, notice);
                return true;
            }
        }
        return false;
    }

    private final Map<String, Instant> nextAllowed = new HashMap<>();

    public synchronized void optOut(String user, String channel) {
        preferences.put(
                user,
                preferences.getOrDefault(user, List.of()).stream()
                        .filter(c -> !c.equals(channel))
                        .toList());
    }

    public synchronized boolean deliver(
            String id, String user, String text, Instant now, Duration spacing) {
        if (sent.containsKey(id)) {
            return send(id, user, text);
        }
        if (spacing.isNegative()) {
            throw new IllegalArgumentException();
        }
        if (now.isBefore(nextAllowed.getOrDefault(user, Instant.MIN))) {
            return false;
        }
        if (!send(id, user, text)) {
            return false;
        }
        nextAllowed.put(user, now.plus(spacing));
        return true;
    }
}
