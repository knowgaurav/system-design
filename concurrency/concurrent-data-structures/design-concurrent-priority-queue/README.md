# Design Concurrent Priority Queue

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** Heap · Linearizable extraction

Insert comparable values and remove a current minimum. Equal priorities retain multiplicity with unspecified tie order.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  Four threads insert 4, 3, 2 and 1. Once all have joined, repeated extraction returns ascending values.

**Trace the demo** · [ConcurrentPriorityQueueDemo](./src/main/java/com/systemdesign/concurrency/concurrentpriorityqueue/ConcurrentPriorityQueueDemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Can I use the result of peek to predict my next extraction?** | A competing thread may insert a smaller value or remove the observed one between calls. |
| **Why lock the whole heap?** | Insert and removal paths can touch the same ancestors. Per-node locks also need a protocol for swapping and resizing. |

## Design Overview

```mermaid
flowchart TD
    N0["Enter monitor"] --> N1["Update heap"] --> N2["Restore minimum at root"] --> N3["Release monitor"]
    N0 -->|Read only| P["Observe root or size"] --> N3
```

## Complexity Analysis

Amortized O(log n) insert, O(log n) extraction, O(1) peek and size, O(n) storage and clear.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.concurrentpriorityqueue`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [ConcurrentPriorityQueue.java](./src/main/java/com/systemdesign/concurrency/concurrentpriorityqueue/ConcurrentPriorityQueue.java) | Guard the heap during insertion and minimum extraction |
| main | [ConcurrentPriorityQueueDemo.java](./src/main/java/com/systemdesign/concurrency/concurrentpriorityqueue/ConcurrentPriorityQueueDemo.java) | Run the Design Concurrent Priority Queue example |
| test | [ConcurrentPriorityQueueTest.java](./src/test/java/com/systemdesign/concurrency/concurrentpriorityqueue/ConcurrentPriorityQueueTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.concurrentpriorityqueue.ConcurrentPriorityQueueTest
java -cp "$classes" com.systemdesign.concurrency.concurrentpriorityqueue.ConcurrentPriorityQueueDemo
```

### Verified Output

```text
Passed 2 checks for ConcurrentPriorityQueue
1
2
3
4
```

## Concurrency and Thread Safety

The queue monitor covers heap growth and every sift operation. A peek gives an observation only. Another consumer may claim that value immediately afterward.

<details>
<summary>Review the implementation of ConcurrentPriorityQueue.extractMin</summary>

```java
public synchronized T extractMin() {
    return heap.poll();
}
```

</details>

## Extensions

For concurrent searches use a skip list keyed by priority and a unique sequence to preserve duplicates. Exact minimum extraction still attracts contention.

## Test Coverage

- [x] `duplicatePriorities()` — Ninety entries with three priorities emerge in sorted order with every duplicate retained.
- [x] `competingConsumers()` — Eighty consumers each remove a different element and leave the heap empty.
