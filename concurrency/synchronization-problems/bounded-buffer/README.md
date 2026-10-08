# Bounded Buffer

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** Counting semaphores · FIFO

Transfer values between producers and consumers without exceeding a fixed capacity.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  A capacity-one buffer accepts 1. The next producer cannot reserve a slot until the consumer removes 1 and returns the space permit.

**Trace the demo** · [BoundedBufferDemo](./src/main/java/com/systemdesign/concurrency/boundedbuffer/BoundedBufferDemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Can a consumer see an unfinished insert?** | The item permit is released after insertion. A consumer still takes the monitor before removing the head. |
| **Why acquire outside the monitor?** | Waiting for space inside it could prevent the consumer from freeing that space. |

## Design Overview

```mermaid
flowchart TD
    N0["Reserve space"] --> N1["Append"] --> N2["Publish item"] --> N3["Remove head"] --> N4["Return space"]
    N4 -->|New slot| N0
```

## Complexity Analysis

Amortized O(1) per transfer and O(capacity) storage, excluding queued callers.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.boundedbuffer`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [BoundedBuffer.java](./src/main/java/com/systemdesign/concurrency/boundedbuffer/BoundedBuffer.java) | Reserve capacity and publish completed insertions |
| main | [BoundedBufferDemo.java](./src/main/java/com/systemdesign/concurrency/boundedbuffer/BoundedBufferDemo.java) | Run the Bounded Buffer example |
| test | [BoundedBufferTest.java](./src/test/java/com/systemdesign/concurrency/boundedbuffer/BoundedBufferTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.boundedbuffer.BoundedBufferTest
java -cp "$classes" com.systemdesign.concurrency.boundedbuffer.BoundedBufferDemo
```

### Verified Output

```text
Passed 2 checks for BoundedBuffer
[1, 2, 3, 4, 5]
```

## Concurrency and Thread Safety

Reserve before touching the deque. Publish the opposite permit only after mutation. The deque monitor protects its links and indices.

<details>
<summary>Review the implementation of BoundedBuffer.produce</summary>

```java
public void produce(T value) throws InterruptedException {
    Objects.requireNonNull(value);
    spaces.acquire();
    synchronized (buffer) {
        buffer.addLast(value);
    }
    items.release();
}
```

</details>

## Extensions

A circular array fixes allocation up front. The blocking queue project shows how to use two conditions for immediate and blocking operations.

## Test Coverage

- [x] `exactlyOnce()` — Fifty producers feed fifty consumers through two slots. Every result is unique and the buffer empties.
- [x] `fifo()` — The first inserted value leaves first regardless of its numeric order.
