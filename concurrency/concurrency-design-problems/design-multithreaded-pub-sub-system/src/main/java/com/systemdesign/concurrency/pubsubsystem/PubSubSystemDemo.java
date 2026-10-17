package com.systemdesign.concurrency.pubsubsystem;

import java.util.ArrayList;

public final class PubSubSystemDemo {
    public static void main(String[] args) throws Exception {
        try (var broker = new PubSubSystem<Integer>(4)) {
            broker.createTopic("scores");
            var messages = new ArrayList<Integer>();
            broker.subscribe("scores", "scoreboard", messages::add);
            broker.publish("scores", 3);
            broker.publish("scores", 7).toCompletableFuture().get();
            System.out.println(messages);
        }
    }
}
