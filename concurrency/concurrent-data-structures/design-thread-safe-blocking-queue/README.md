# Design Thread-Safe Blocking Queue

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** Two conditions · Interruptible FIFO

Block producers on a full queue and consumers on an empty one. Offer and poll return immediately after acquiring the lock.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  Insert 10 into a single slot. Offering 20 fails without touching the head. Taking 10 restores capacity.

**Trace the demo** · [BlockingQueueDemo](./src/main/java/com/systemdesign/concurrency/blockingqueue/BlockingQueueDemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why check for null before waiting to insert?** | Null denotes absence. Reject it immediately even when the queue is full. |
| **Why two conditions?** | Only a consumer benefits from a new item. Only a producer benefits from free space. A shared condition may wake the wrong role. |

## Design Overview

```mermaid
flowchart TD
    N0["Acquire lock"] --> N1["Await space or data"] --> N2["Mutate deque"] --> N3["Signal opposite side"]
    N3 -->|Wake peer| N1
```

## Complexity Analysis

Amortized O(1) deque work per call and O(capacity) space, with unbounded waiting for a peer.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.blockingqueue`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [BlockingQueue.java](./src/main/java/com/systemdesign/concurrency/blockingqueue/BlockingQueue.java) | Coordinate both blocking and immediate FIFO operations |
| main | [BlockingQueueDemo.java](./src/main/java/com/systemdesign/concurrency/blockingqueue/BlockingQueueDemo.java) | Run the Design Thread-Safe Blocking Queue example |
| test | [BlockingQueueTest.java](./src/test/java/com/systemdesign/concurrency/blockingqueue/BlockingQueueTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.blockingqueue.BlockingQueueTest
java -cp "$classes" com.systemdesign.concurrency.blockingqueue.BlockingQueueDemo
```

### Verified Output

```text
Passed 2 checks for BlockingQueue
Second offer = false
Head = 10
```

## Concurrency and Thread Safety

The lock protects both predicates and mutations. Await releases it atomically and reacquires it before returning. Each loop rechecks after a signal or spurious wakeup.

<details>
<summary>Review the implementation of BlockingQueue.take</summary>

```java
public T take() throws InterruptedException {
    lock.lockInterruptibly();
    try {
        while (queue.isEmpty()) data.await();
        return remove();
    } finally {
        lock.unlock();
    }
}
```

</details>

## Extensions

A two-lock linked queue permits one insertion and one removal concurrently. Transitions between empty and nonempty then need cross-lock signaling.

## Test Coverage

- [x] `manyToMany()` — Eighty unique transfers complete through one slot and restore its capacity.
- [x] `nonBlockingAndInterrupted()` — An interrupted producer and a rejected offer preserve the original head.
