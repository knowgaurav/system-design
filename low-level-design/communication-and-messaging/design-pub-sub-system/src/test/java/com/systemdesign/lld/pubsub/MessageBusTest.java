package com.systemdesign.lld.pubsub;

import java.util.*;

public class MessageBusTest {
    public static void main(String[] args) throws Exception {
        if (!MessageBusTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var topic = new Topic("events");
        var received = new java.util.concurrent.CopyOnWriteArrayList<String>();
        Subscriber sub = new Subscriber() {
            public String getId() { return "S"; }
            public void onMessage(Message m) { received.add(m.getPayload()); }
        };
        topic.addSubscriber(sub);
        topic.broadcast(new Message("first"));
        topic.removeSubscriber(sub);
        topic.broadcast(new Message("second"));
        assert received.equals(List.of("first"));
        System.out.println("Passed — Unsubscribe stops delivery");
    }
}
