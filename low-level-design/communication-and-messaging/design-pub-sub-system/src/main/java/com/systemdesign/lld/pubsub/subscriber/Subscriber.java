package com.systemdesign.lld.pubsub.subscriber;

import com.systemdesign.lld.pubsub.entities.Message;

@FunctionalInterface
public interface Subscriber {
    boolean receive(Message message);
}
