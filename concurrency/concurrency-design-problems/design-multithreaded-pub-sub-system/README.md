# Design Multithreaded Pub-Sub System

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** Asynchronous fan-out · Backpressure

Create topics and deliver each accepted publication to the current subscribers in a common order. Use immutable payloads.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  A scoreboard receives 3 then 7. Awaiting the second receipt implies the first handler finished. Unsubscribing affects subsequent messages only.

**Trace the demo** · [PubSubSystemDemo](./src/main/java/com/systemdesign/concurrency/pubsubsystem/PubSubSystemDemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **What happens to already accepted messages on unsubscribe?** | Existing drains keep their subscriber reference. Future publications omit that subscription. |
| **What if a listener stalls?** | Its outstanding limit rejects the next publication for the entire topic. This preserves all-or-none admission and bounds each active subscription. |

## Design Overview

```mermaid
flowchart TD
    N0["Lock membership"] --> N1["Check all capacities"] --> N2["Enqueue per listener"] --> N3["Drain in order"] --> N4["Complete receipt"]
    N1 -->|Mailbox full| R["Reject for every subscriber"]
```

## Complexity Analysis

O(s) admission for s subscribers, O(s × capacity) outstanding deliveries for a fixed set of subscriptions.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.pubsubsystem`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [PubSubSystem.java](./src/main/java/com/systemdesign/concurrency/pubsubsystem/PubSubSystem.java) | Manage membership and admit a message to every current listener |
| main | [PubSubSystemDemo.java](./src/main/java/com/systemdesign/concurrency/pubsubsystem/PubSubSystemDemo.java) | Run the Design Multithreaded Pub-Sub System example |
| main | [Subscriber.java](./src/main/java/com/systemdesign/concurrency/pubsubsystem/Subscriber.java) | Serialize one mailbox and finish delivery receipts |
| test | [PubSubSystemTest.java](./src/test/java/com/systemdesign/concurrency/pubsubsystem/PubSubSystemTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.pubsubsystem.PubSubSystemTest
java -cp "$classes" com.systemdesign.concurrency.pubsubsystem.PubSubSystemDemo
```

### Verified Output

```text
Passed 2 checks for PubSubSystem
[3, 7]
```

## Concurrency and Thread Safety

A short broker monitor orders admission and checks every mailbox before enqueueing. One drain per subscriber calls handlers outside locks. Exceptions fail receipts and leave the drain usable.

<details>
<summary>Review the implementation of PubSubSystem.publish</summary>

```java
public synchronized CompletionStage<Void> publish(String topic, T message) {
    ensureOpen();
    var targets = subscribers(topic).values();
    for (var s : targets) {
        if (s.pending() >= capacity) throw new RejectedExecutionException("subscriber full");
    }
    var receipts = new ArrayList<CompletableFuture<Void>>();
    for (var s : targets) receipts.add(s.enqueue(message, delivery));
    return CompletableFuture.allOf(receipts.toArray(CompletableFuture<?>[]::new)).minimalCompletionStage();
}
```

</details>

## Extensions

For independent drop policies, return per-subscriber receipts. Close from the owner. Handlers must avoid waiting for later deliveries on their own subscription.

## Test Coverage

- [x] `consistentDeliveryOrder()` — Two listeners see identical sequences from sixty publishers. Only the remaining listener receives the next item.
- [x] `backpressure()` — Holding a handler open fills a one-slot mailbox. The next publication is rejected.
