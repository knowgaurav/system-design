package com.systemdesign.lld.notifications.extensions;

import com.systemdesign.lld.notifications.NotificationService;
import com.systemdesign.lld.notifications.decorator.RetryableGatewayDecorator;
import com.systemdesign.lld.notifications.entities.Notification;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Set;

public final class Outbox {
    private record Entry(Notification notification, Instant due, int attempt) {}

    private final PriorityQueue<Entry> queue =
            new PriorityQueue<>(
                    Comparator.comparing(Entry::due).thenComparing(e -> e.notification.id()));
    private final List<Notification> dead = new ArrayList<>();
    private final Set<String> ids = new HashSet<>();
    private final NotificationService service;
    private final int attempts;

    public Outbox(NotificationService service, int attempts) {
        if (attempts < 1) {
            throw new IllegalArgumentException();
        }
        this.service = service;
        this.attempts = attempts;
    }

    public synchronized boolean schedule(Notification notice, Instant due) {
        Objects.requireNonNull(due);
        if (!ids.add(notice.id())) {
            return false;
        }
        queue.add(new Entry(notice, due, 0));
        return true;
    }

    public synchronized void poll(Instant now) {
        while (!queue.isEmpty() && !queue.element().due.isAfter(now)) {
            var e = queue.remove();
            var n = e.notification;
            boolean ok;
            try {
                ok =
                        service.deliver(
                                n.id(), n.recipient().name(), n.text(), now, Duration.ofSeconds(1));
            } catch (RuntimeException failure) {
                ok = false;
            }
            if (!ok) {
                if (e.attempt + 1 >= attempts) {
                    dead.add(n);
                } else {
                    queue.add(
                            new Entry(
                                    n,
                                    now.plusSeconds(RetryableGatewayDecorator.delay(e.attempt)),
                                    e.attempt + 1));
                }
            }
        }
    }

    public synchronized List<Notification> deadLetters() {
        return List.copyOf(dead);
    }
}
