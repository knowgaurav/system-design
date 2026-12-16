# Design Pub Sub System

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Generics, subscriber snapshots

Subscribe typed callbacks to a topic and publish events synchronously in registration order.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class PubSubDemo {
        +main()
    }
    class Journal {
        +append()
        +rewind()
        +poll()
        +checkpoint()
    }
    class AlertSubscriber {
        +receive()
    }
    class Message
    class NewsSubscriber {
        +receive()
    }
    class Topic {
        +matching()
    }
    class Subscriber
    PubSubDemo ..> Journal
    PubSubDemo ..> AlertSubscriber
    Journal ..> Message
    Journal ..> Subscriber
    AlertSubscriber ..> Message
    AlertSubscriber ..|> Subscriber
    NewsSubscriber ..> Message
    NewsSubscriber ..|> Subscriber
    Topic ..> Message
    Subscriber ..> Message
```

### Rules and scope

Closing a subscription is idempotent. Changes during delivery affect later snapshots. A handler exception is collected so the other handlers still run.

## Complexity and Trade-offs

Copying S handlers costs O(S) time and space per publish. Callbacks run outside the lock, so two publishers may invoke a subscriber concurrently.

## Extensions

Partitioned journal, durable cursors, replay, topic and payload filters, acknowledgment and retry.

Ordered delivery within a subscribed partition stops on the first failed message. The explicit checkpoint stores messages and offsets. Replay can reset a cursor to zero.

## Concurrency and Thread Safety

A per-partition lock protects log appends. Each subscriber cursor advances only on a successful acknowledgment or an intentional filter skip. Publishing live events snapshots subscribers before fan-out.

## Test Coverage

- **Behavior**  [`topicIsolation`](./src/test/java/com/systemdesign/lld/pubsub/MessageBusTest.java), [`subscriberFailure`](./src/test/java/com/systemdesign/lld/pubsub/MessageBusTest.java), [`subscribeDuringDelivery`](./src/test/java/com/systemdesign/lld/pubsub/MessageBusTest.java), [`retryAndReplay`](./src/test/java/com/systemdesign/lld/pubsub/MessageBusTest.java), [`checkpoint`](./src/test/java/com/systemdesign/lld/pubsub/MessageBusTest.java), [`filterNews`](./src/test/java/com/systemdesign/lld/pubsub/MessageBusTest.java)
- **Concurrency**  [`partitionRace`](./src/main/java/com/systemdesign/lld/pubsub/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`PubSubDemo.java`](./src/main/java/com/systemdesign/lld/pubsub/PubSubDemo.java)
- [`PubSubService.java`](./src/main/java/com/systemdesign/lld/pubsub/PubSubService.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/pubsub/concurrency/ConcurrencyDemo.java)

**entities**

- [`Message.java`](./src/main/java/com/systemdesign/lld/pubsub/entities/Message.java)
- [`Topic.java`](./src/main/java/com/systemdesign/lld/pubsub/entities/Topic.java)

**extensions**

- [`Journal.java`](./src/main/java/com/systemdesign/lld/pubsub/extensions/Journal.java)
- [`Subscription.java`](./src/main/java/com/systemdesign/lld/pubsub/extensions/Subscription.java)

**subscriber**

- [`AlertSubscriber.java`](./src/main/java/com/systemdesign/lld/pubsub/subscriber/AlertSubscriber.java)
- [`NewsSubscriber.java`](./src/main/java/com/systemdesign/lld/pubsub/subscriber/NewsSubscriber.java)
- [`Subscriber.java`](./src/main/java/com/systemdesign/lld/pubsub/subscriber/Subscriber.java)

**tests**

- [`MessageBusTest.java`](./src/test/java/com/systemdesign/lld/pubsub/MessageBusTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.pubsub.MessageBusTest
java -cp out com.systemdesign.lld.pubsub.PubSubDemo
java -cp out com.systemdesign.lld.pubsub.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] topicIsolation
  [PASS] subscriberFailure
  [PASS] subscribeDuringDelivery
  [PASS] retryAndReplay
  [PASS] checkpoint
  [PASS] partitionRace
  [PASS] filterNews
Results: 7 passed, 0 failed
Alert Order ready
Verified partitionRace
```
