package com.systemdesign.lld.notifications.factory;

import com.systemdesign.lld.notifications.entities.Notification;
import com.systemdesign.lld.notifications.entities.Recipient;
import com.systemdesign.lld.notifications.enums.NotificationType;
import com.systemdesign.lld.notifications.strategy.EmailGateway;
import com.systemdesign.lld.notifications.strategy.NotificationGateway;
import com.systemdesign.lld.notifications.strategy.PushGateway;
import com.systemdesign.lld.notifications.strategy.SmsGateway;

import java.util.Map;
import java.util.function.BiConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class NotificationFactory {
    private NotificationFactory() {}

    public static Notification render(
            String id, String user, String template, Map<String, String> data) {
        var tokens = Pattern.compile("[{](\\w+)[}]").matcher(template);
        String text =
                tokens.replaceAll(
                        m -> {
                            var value = data.get(m.group(1));
                            if (value == null) {
                                throw new IllegalArgumentException("Missing " + m.group(1));
                            }
                            return Matcher.quoteReplacement(value);
                        });
        return new Notification(id, new Recipient(user), text);
    }

    public static NotificationGateway gateway(
            NotificationType type, BiConsumer<String, String> transport) {
        return switch (type) {
            case EMAIL -> new EmailGateway(transport);
            case PUSH -> new PushGateway(transport);
            case SMS -> new SmsGateway(transport);
        };
    }
}
