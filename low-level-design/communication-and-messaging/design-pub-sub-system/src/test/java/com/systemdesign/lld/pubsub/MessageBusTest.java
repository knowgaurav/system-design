package com.systemdesign.lld.pubsub;

import com.systemdesign.lld.pubsub.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.pubsub.entities.Message;
import com.systemdesign.lld.pubsub.entities.Topic;
import com.systemdesign.lld.pubsub.extensions.Journal;
import com.systemdesign.lld.pubsub.subscriber.NewsSubscriber;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public final class MessageBusTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("topicIsolation", MessageBusTest::topicIsolation);
        run("subscriberFailure", MessageBusTest::subscriberFailure);
        run("subscribeDuringDelivery", MessageBusTest::subscribeDuringDelivery);
        run("retryAndReplay", MessageBusTest::retryAndReplay);
        run("checkpoint", MessageBusTest::checkpoint);
        run("partitionRace", ConcurrencyDemo::partitionRace);
        run("filterNews", MessageBusTest::filterNews);
        System.out.printf("Results: %d passed, %d failed%n", passed, failed);
        if (failed != 0) {
            throw new AssertionError(failed + " test(s) failed");
        }
    }

    private static void run(String name, Runnable test) {
        try {
            test.run();
            passed++;
            System.out.println("  [PASS] " + name);
        } catch (AssertionError | RuntimeException failure) {
            failed++;
            System.err.println("  [FAIL] " + name);
            failure.printStackTrace();
        }
    }

    private static void topicIsolation() {
        var bus = new PubSubService<String>();
        var log = new ArrayList<String>();
        var sub = bus.subscribe("orders", log::add);
        bus.publish("users", "ignored");
        bus.publish("orders", "one");
        sub.close();
        sub.close();
        bus.publish("orders", "two");
        if (!(log.equals(List.of("one")))) {
            throw new AssertionError("log.equals(List.of(\"one\"))");
        }
    }

    private static void subscriberFailure() {
        var bus = new PubSubService<Integer>();
        var log = new ArrayList<Integer>();
        bus.subscribe(
                "a",
                n -> {
                    throw new IllegalStateException();
                });
        bus.subscribe("a", log::add);
        if (!(bus.publish("a", 1).size() == 1)) {
            throw new AssertionError("bus.publish(\"a\",1).size()==1");
        }
        if (!(log.equals(List.of(1)))) {
            throw new AssertionError("log.equals(List.of(1))");
        }
    }

    private static void subscribeDuringDelivery() {
        var bus = new PubSubService<Integer>();
        var log = new ArrayList<Integer>();
        bus.subscribe("events", n -> bus.subscribe("events", log::add));
        bus.publish("events", 1);
        bus.publish("events", 2);
        if (!(log.equals(List.of(2)))) {
            throw new AssertionError("log.equals(List.of(2))");
        }
    }

    private static void retryAndReplay() {
        var j = new Journal(2);
        int p = j.append("alerts", "a", "text");
        var attempts = new AtomicInteger();
        check(
                j.poll("U", p, m -> true, m -> attempts.incrementAndGet() > 1, 1) == 1,
                "j.poll(\"U\",p,m->true,m->attempts.incrementAndGet()>1,1)==1");
        check(j.poll("U", p, m -> true, m -> true, 0) == 0, "j.poll(\"U\",p,m->true,m->true,0)==0");
        j.rewind("U", p);
        check(
                j.poll("U", p, m -> m.text().startsWith("t"), m -> true, 0) == 1,
                "j.poll(\"U\",p,m->m.text().startsWith(\"t\"),m->true,0)==1");
    }

    private static void checkpoint() {
        try {
            Path path = Files.createTempFile("bus", ".bin");
            try {
                var j = new Journal(1);
                j.append("a", "a", "x");
                j.poll("U", 0, m -> true, m -> true, 0);
                j.append("a", "a", "y");
                j.checkpoint(path);
                var copy = Journal.load(path);
                check(
                        copy.poll("U", 0, m -> true, m -> m.text().equals("y"), 0) == 1,
                        "copy.poll(\"U\",0,m->true,m->m.text().equals(\"y\"),0)==1");
            } finally {
                Files.deleteIfExists(path);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void filterNews() {
        var service = new PubSubService<Message>();
        var topic = new Topic("city");
        var inbox = new ArrayList<String>();
        var reader = new NewsSubscriber(inbox::add);
        var accepts = topic.matching(text -> text.startsWith("road"));
        service.subscribe(
                topic.name(),
                event -> {
                    if (accepts.test(event)) {
                        reader.receive(event);
                    }
                });
        service.publish("city", new Message("city", "1", "bike"));
        service.publish("city", new Message("city", "2", "road closed"));
        check(
                inbox.equals(List.of("city road closed")),
                "inbox.equals(List.of(\"city road closed\"))");
    }
}
