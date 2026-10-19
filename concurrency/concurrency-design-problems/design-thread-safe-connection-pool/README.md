# Design Thread-Safe Connection Pool

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** Timed wait · Lease ownership

Lease a zero-based connection ID. This local API returns -1 on timeout, throws on closed acquisition and accepts returns of outstanding leases after close.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  Lease the only ID and immediately ask for a second. Zero wait yields -1. Returning the first restores one free connection.

**Trace the demo** · [ConnectionPoolDemo](./src/main/java/com/systemdesign/concurrency/connectionpool/ConnectionPoolDemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why measure the remaining timeout?** | An unrelated wakeup must not restart the whole wait budget. |
| **Why validate returns?** | Enqueueing the same free ID twice could lease a connection to two callers. Unknown and already-free IDs are rejected. |

## Design Overview

```mermaid
flowchart TD
    N0["Check open"] --> N1["Wait within budget"] --> N2["Transfer free ID"] --> N3["Validate return"] --> N4["Wake waiters"]
    N1 -->|Budget exhausted| T["Return timeout"]
    N4 --> N1
```

## Complexity Analysis

Expected O(1) bookkeeping per operation plus O(w) wakeups and O(capacity) connection state.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.connectionpool`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [ConnectionPool.java](./src/main/java/com/systemdesign/concurrency/connectionpool/ConnectionPool.java) | Track free and leased IDs and wake timed waiters |
| main | [ConnectionPoolDemo.java](./src/main/java/com/systemdesign/concurrency/connectionpool/ConnectionPoolDemo.java) | Run the Design Thread-Safe Connection Pool example |
| test | [ConnectionPoolTest.java](./src/test/java/com/systemdesign/concurrency/connectionpool/ConnectionPoolTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.connectionpool.ConnectionPoolTest
java -cp "$classes" com.systemdesign.concurrency.connectionpool.ConnectionPoolDemo
```

### Verified Output

```text
Passed 2 checks for ConnectionPool
While leased = -1
Free = 1
```

## Concurrency and Thread Safety

One monitor transfers IDs between free and leased sets. Every wakeup recomputes remaining time from a monotonic deadline. Close wakes all waiters.

<details>
<summary>Review the implementation of ConnectionPool.acquire</summary>

```java
public synchronized int acquire(long timeoutMs) throws InterruptedException {
    if (timeoutMs < 0) throw new IllegalArgumentException();
    long remaining = TimeUnit.MILLISECONDS.toNanos(timeoutMs);
    long deadline = System.nanoTime() + remaining;
    while (!closed && free.isEmpty()) {
        if (remaining <= 0) return -1;
        TimeUnit.NANOSECONDS.timedWait(this, remaining);
        remaining = deadline - System.nanoTime();
    }
    if (closed) throw new IllegalStateException("pool closed");
    int id = free.removeFirst();
    leased.add(id);
    return id;
}
```

</details>

## Extensions

To distinguish a stale return after the same ID is leased again, issue a generation number with each lease and require both values on return.

## Test Coverage

- [x] `exclusiveLeases()` — Eighty borrowers never share a live ID and restore all three connections.
- [x] `closeAndDoubleRelease()` — Immediate exhaustion, a return after close, duplicate release and closed acquisition follow the local contract.
