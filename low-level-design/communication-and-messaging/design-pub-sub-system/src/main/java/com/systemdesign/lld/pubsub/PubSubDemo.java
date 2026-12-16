package com.systemdesign.lld.pubsub;

import com.systemdesign.lld.pubsub.extensions.Journal;
import com.systemdesign.lld.pubsub.subscriber.AlertSubscriber;

public final class PubSubDemo {
    public static void main(String[] args) throws Exception {
        var journal = new Journal(3);
        int p = journal.append("alerts", "cart", "Order ready");
        journal.poll(
                "ops",
                p,
                m -> m.topic().equals("alerts"),
                new AlertSubscriber(System.out::println),
                1);
    }
}
