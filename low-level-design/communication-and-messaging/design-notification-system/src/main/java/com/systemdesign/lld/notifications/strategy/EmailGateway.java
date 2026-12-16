package com.systemdesign.lld.notifications.strategy;

import java.util.function.BiConsumer;

public record EmailGateway(BiConsumer<String, String> transport) implements NotificationGateway {
    public boolean deliver(String to, String text) {
        transport.accept(to, text);
        return true;
    }
}
