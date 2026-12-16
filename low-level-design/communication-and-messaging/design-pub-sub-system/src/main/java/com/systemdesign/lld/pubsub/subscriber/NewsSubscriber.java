package com.systemdesign.lld.pubsub.subscriber;

import com.systemdesign.lld.pubsub.entities.Message;

import java.util.function.Consumer;

public record NewsSubscriber(Consumer<String> sink) implements Subscriber {
    public boolean receive(Message message) {
        sink.accept(message.topic() + " " + message.text());
        return true;
    }
}
