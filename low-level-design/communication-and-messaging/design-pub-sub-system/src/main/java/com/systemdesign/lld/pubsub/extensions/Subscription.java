package com.systemdesign.lld.pubsub.extensions;

@FunctionalInterface
public interface Subscription extends AutoCloseable {
    @Override
    void close();
}
