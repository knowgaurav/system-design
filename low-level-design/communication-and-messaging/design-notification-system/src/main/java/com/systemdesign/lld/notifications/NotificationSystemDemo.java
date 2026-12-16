package com.systemdesign.lld.notifications;

import com.systemdesign.lld.notifications.extensions.Outbox;
import com.systemdesign.lld.notifications.factory.NotificationFactory;
import com.systemdesign.lld.notifications.strategy.EmailGateway;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class NotificationSystemDemo {
    public static void main(String[] args) throws Exception {
        var service = new NotificationService();
        service.register("mail", new EmailGateway((to, text) -> System.out.println(text)));
        service.prefer("Sam", List.of("mail"));
        var box = new Outbox(service, 3);
        box.schedule(
                NotificationFactory.render("a", "Sam", "Hi {name}", Map.of("name", "Sam")),
                Instant.EPOCH);
        box.poll(Instant.EPOCH);
    }
}
