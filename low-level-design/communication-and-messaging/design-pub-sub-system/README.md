# Design Pub Sub System

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Publisher and Subscriber`, `Topic registry`, `Replay`, `Acknowledgements`

`PubSubService` locates a `Topic` by name. Each topic maintains its own `Subscriber` set and broadcasts a `Message` through a shared callback. Publishers need no knowledge of the concrete recipients.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-pub-sub#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  A subscriber leaves during a broadcast. Decide which subscription snapshot belongs to this message. The removed subscriber should disappear from subsequent deliveries.

**Trace the demo** · [PubSubDemo](./src/main/java/com/systemdesign/lld/pubsub/PubSubDemo.java)

After SportsFan2 unsubscribes from SPORTS, the next sports message still reaches SportsFan1. Removing one subscriber leaves the topic intact.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why snapshot the subscribers?** | Concurrent subscription changes can invalidate an active iteration. Copy membership under protection, then call the chosen recipients outside the membership lock. |
| **How does durable replay change delivery?** | Keep the last acknowledged position per subscriber and partition. After a restart, resume from that position. A failed delivery can be retried. |
| **What happens to ordering after partitioning?** | Keep related messages on the same partition when they require ordering. Independent partitions can advance at different speeds. |
| **What happens to filtered messages during replay?** | Advance the subscription cursor past messages that do not match. Stop at an unacknowledged matching message so retry can deliver it again. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class Message {
        -String payload
        -Instant timestamp
        +Message(String payload)
        +toString() String
    }

    class Subscriber {
        <<interface>>
        +onMessage(Message message) void
    }

    class AlertSubscriber {
        -String id
        +AlertSubscriber(String id)
        +onMessage(Message message) void
    }

    class NewsSubscriber {
        -String id
        +NewsSubscriber(String id)
        +onMessage(Message message) void
    }

    class Topic {
        -String name
        -Set~Subscriber~ subscribers
        +Topic(String name)
        +addSubscriber(Subscriber subscriber) void
        +removeSubscriber(Subscriber subscriber) void
        +broadcast(Message message) void
    }

    class PubSubService {
        -PubSubService INSTANCE
        -Map~String, Topic~ topicRegistry
        -PubSubService()
        +getInstance() PubSubService
        +createTopic(String topicName) void
        +subscribe(String topicName, Subscriber subscriber) void
        +unsubscribe(String topicName, Subscriber subscriber) void
        +publish(String topicName, Message message) void
        +shutdown() void
    }

    Subscriber <|.. AlertSubscriber
    Subscriber <|.. NewsSubscriber
    PubSubService *-- Topic : manages
    Topic o--> Subscriber : has
    Topic ..> Message : broadcasts
    PubSubService ..> Message : publishes
    Subscriber ..> Message : receives
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Subscribe | $O(1)$ | $O(1)$ | Expected hash-set insertion for a known topic. |
| Broadcast from a snapshot | $O(S)$ | $O(S)$ | Copy S recipients and invoke each once, excluding handler work. |

---

## Project Layout

```text
design-pub-sub-system/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/pubsub/
    │   ├── entities/
    │   │   ├── Message.java          # payload, timestamp
    │   │   └── Topic.java            # addSubscriber(), removeSubscriber()
    │   ├── subscriber/
    │   │   ├── AlertSubscriber.java  # Subscriber · onMessage()
    │   │   ├── NewsSubscriber.java   # Subscriber · onMessage()
    │   │   └── Subscriber.java       # onMessage()
    │   ├── PubSubDemo.java           # Run the course scenarios
    │   └── PubSubService.java        # createTopic(), subscribe()
    └── test/java/com/systemdesign/lld/pubsub/
        └── MessageBusTest.java       # Unsubscribe stops delivery
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `entities` | [Message.java](./src/main/java/com/systemdesign/lld/pubsub/entities/Message.java) · [Topic.java](./src/main/java/com/systemdesign/lld/pubsub/entities/Topic.java) |
| `subscriber` | [AlertSubscriber.java](./src/main/java/com/systemdesign/lld/pubsub/subscriber/AlertSubscriber.java) · [NewsSubscriber.java](./src/main/java/com/systemdesign/lld/pubsub/subscriber/NewsSubscriber.java) · [Subscriber.java](./src/main/java/com/systemdesign/lld/pubsub/subscriber/Subscriber.java) |
| Main | [PubSubDemo.java](./src/main/java/com/systemdesign/lld/pubsub/PubSubDemo.java) · [PubSubService.java](./src/main/java/com/systemdesign/lld/pubsub/PubSubService.java) |
| Local test | [MessageBusTest.java](./src/test/java/com/systemdesign/lld/pubsub/MessageBusTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-pub-sub#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-pub-sub#5-run-and-test)

From this folder, run the local check for **unsubscribe stops delivery** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.pubsub.MessageBusTest
java -cp "$classes" com.systemdesign.lld.pubsub.PubSubDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Unsubscribe stops delivery

Topic SPORTS created
Topic TECH created
Topic WEATHER created
Subscriber 'SportsFan1' subscribed to topic: SPORTS
Subscriber 'SportsFan2' subscribed to topic: SPORTS
Subscriber 'AllNewsReader' subscribed to topic: SPORTS
Subscriber 'SystemAdmin' subscribed to topic: SPORTS
Subscriber 'Techie1' subscribed to topic: TECH
Subscriber 'AllNewsReader' subscribed to topic: TECH

--- Publishing Messages ---
Publishing message to topic: SPORTS
[Subscriber SportsFan1] received message 'Team A wins the championship!'
[Subscriber SportsFan2] received message 'Team A wins the championship!'
[Subscriber AllNewsReader] received message 'Team A wins the championship!'
!!! [ALERT - SystemAdmin] : 'Team A wins the championship!' !!!
Publishing message to topic: TECH
[Subscriber Techie1] received message 'New AI model released.'
[Subscriber AllNewsReader] received message 'New AI model released.'
Publishing message to topic: WEATHER

--- Unsubscribing a user and re-publishing ---
Subscriber 'SportsFan2' unsubscribed from topic: SPORTS
Publishing message to topic: SPORTS
[Subscriber SportsFan1] received message 'Major player traded to Team B.'
[Subscriber AllNewsReader] received message 'Major player traded to Team B.'
!!! [ALERT - SystemAdmin] : 'Major player traded to Team B.' !!!
PubSubService shutting down...
PubSubService shutdown complete.
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-pub-sub#6-concurrency-and-thread-safety)

A concurrent topic registry and copy-on-write subscriber set support iteration during subscription changes. A callback already in a publisher’s snapshot may still run after unsubscribe.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
public class Topic {

    private final Set<Subscriber> subscribers = new CopyOnWriteArraySet<>();

    public void broadcast(Message message) {

        for (Subscriber subscriber : subscribers) {
            subscriber.onMessage(message);
        }
    }
}
```

```java
public class PubSubService {
    private final Map<String, Topic> topicRegistry = new ConcurrentHashMap<>();

    public void createTopic(String topicName) {

        topicRegistry.putIfAbsent(topicName, new Topic(topicName));
    }
}
```

```java
public synchronized void addSubscriber(Subscriber subscriber, int fromOffset) {
    subscribers.add(subscriber);

    for (int i = fromOffset; i < messageLog.size(); i++) {
        Message missed = messageLog.get(i);
        subscriber.onMessage(missed);
    }
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-pub-sub#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Durable Subscriptions and Message Replay</summary>

```java
public class DurableTopic extends Topic {
    private final List<Message> messageLog = new CopyOnWriteArrayList<>();
    private final Map<String, Integer> offsets = new ConcurrentHashMap<>();

    public DurableTopic(String name) {
        super(name);
    }

    @Override
    public void broadcast(Message message) {
        messageLog.add(message);
        super.broadcast(message);
    }

    public void replayFor(Subscriber subscriber) {
        int from = offsets.getOrDefault(subscriber.getId(), 0);
        for (int i = from; i < messageLog.size(); i++) {
            subscriber.onMessage(messageLog.get(i));
        }
        offsets.put(subscriber.getId(), messageLog.size());
    }
}
```

</details>

<details>
<summary>Content and Topic Filtering</summary>

```java
public class FilteredSubscriber implements Subscriber {
    private final Subscriber delegate;
    private final Predicate<Message> filter;

    public FilteredSubscriber(Subscriber delegate, Predicate<Message> filter) {
        this.delegate = delegate;
        this.filter = filter;
    }

    public String getId() { return delegate.getId(); }

    @Override
    public void onMessage(Message message) {

        if (filter.test(message)) {
            delegate.onMessage(message);
        }
    }
}
```

</details>

<details>
<summary>Delivery Acknowledgements and Retry</summary>

```java
private void deliverWithRetry(Subscriber subscriber, Message message) {
    int maxAttempts = 3;
    for (int attempt = 1; attempt <= maxAttempts; attempt++) {
        try {
            subscriber.onMessage(message);
            return;
        } catch (Exception e) {
            if (attempt == maxAttempts) {
                deadLetterQueue.add(new FailedDelivery(subscriber, message));
            } else {
                sleepBackoff(attempt);
            }
        }
    }
}
```

</details>

<details>
<summary>Topic Partitioning for Throughput</summary>

```java
public class PartitionedTopic {
    private final List<Topic> partitions;

    public PartitionedTopic(String name, int partitionCount) {
        partitions = new ArrayList<>();
        for (int i = 0; i < partitionCount; i++) {
            partitions.add(new Topic(name + "-p" + i));
        }
    }

    public void broadcast(String key, Message message) {

        int index = Math.abs(key.hashCode()) % partitions.size();
        partitions.get(index).broadcast(message);
    }
}
```

</details>
