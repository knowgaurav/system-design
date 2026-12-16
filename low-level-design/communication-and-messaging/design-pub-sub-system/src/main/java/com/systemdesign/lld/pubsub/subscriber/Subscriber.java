package com.systemdesign.lld.pubsub;

interface Subscriber {
    String getId();
    void onMessage(Message message);
}
