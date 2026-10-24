# Design Lock-Free Queue

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** Michael–Scott queue · CAS helping

Support nonblocking FIFO insertion and removal. Null is reserved for an empty result.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  A producer links A but pauses before moving the tail. A second producer sees the link, helps move the tail and then appends B.

**Trace the demo** · [LockFreeQueueDemo](./src/main/java/com/systemdesign/concurrency/lockfreequeue/LockFreeQueueDemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why move the head to the next item?** | The next node becomes the new dummy. A single winning CAS both advances the head and grants ownership of its value. |
| **Can one thread starve?** | Yes. Failed CAS attempts imply progress elsewhere, without guaranteeing progress for a particular caller. |

## Design Overview

```mermaid
flowchart TD
    N0["Observe tail"] --> N1["Help lagging pointer"] --> N2["Link new node"] --> N3["Advance tail"]
    N1 -->|Tail already moved| N0
    N2 -->|CAS lost| N0
```

## Complexity Analysis

O(1) uncontended operations with unbounded individual retries and O(n + 1) live nodes excluding paused references.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.lockfreequeue`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [LockFreeQueue.java](./src/main/java/com/systemdesign/concurrency/lockfreequeue/LockFreeQueue.java) | Link new nodes and move the dummy head with CAS |
| main | [LockFreeQueueDemo.java](./src/main/java/com/systemdesign/concurrency/lockfreequeue/LockFreeQueueDemo.java) | Run the Design Lock-Free Queue example |
| main | [Node.java](./src/main/java/com/systemdesign/concurrency/lockfreequeue/Node.java) | Publish one item and its atomic successor |
| test | [LockFreeQueueTest.java](./src/test/java/com/systemdesign/concurrency/lockfreequeue/LockFreeQueueTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.lockfreequeue.LockFreeQueueTest
java -cp "$classes" com.systemdesign.concurrency.lockfreequeue.LockFreeQueueDemo
```

### Verified Output

```text
Passed 2 checks for LockFreeQueue
A B
Empty = true
```

## Concurrency and Thread Safety

The successful link CAS publishes a node. A successful head CAS claims its value once. Old nodes are never recycled, so a stale Java reference cannot name a reused node.

<details>
<summary>Review the implementation of LockFreeQueue.dequeue</summary>

```java
public T dequeue() {
    while (true) {
        var dummy = head.get();
        var last = tail.get();
        var next = dummy.next.get();
        if (head.get() != dummy) continue;
        if (next == null) return null;
        if (dummy == last) {
            tail.compareAndSet(last, next);
        } else if (head.compareAndSet(dummy, next)) {
            return next.value;
        }
    }
}
```

</details>

## Extensions

The current dummy retains the last dequeued value. A variant can clear its payload after a successful claim. Manual node reuse requires a reclamation scheme.

## Test Coverage

- [x] `manyProducersAndConsumers()` — One hundred workers exchange 2,000 distinct values with no loss or duplication.
- [x] `sentinelMoves()` — An empty read and two ordered removals leave a valid empty queue.
