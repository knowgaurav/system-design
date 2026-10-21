# Design Concurrent HashMap

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** Lock striping · Atomic initialization

Implement a non-null map with per-key updates and concurrent readers. Keys must keep a stable hash code.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  Fifty callers ask for the same missing ID. One factory runs. All callers find the result in the same segment.

**Trace the demo** · [ConcurrentMapDemo](./src/main/java/com/systemdesign/concurrency/concurrentmap/ConcurrentMapDemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why allocate a table per lock?** | Two locks on a shared ordinary hash table would leave resize operations unprotected. |
| **Is size a snapshot?** | It samples stripes one at a time. Iteration copies each segment independently and tolerates later updates, but different segments can reflect different moments. |

## Design Overview

```mermaid
flowchart TD
    N0["Hash key"] --> N1["Choose stripe"] --> N2["Acquire read or write lock"] --> N3["Access local table"]
    N1 -->|Other key| S["Independent segment lock"]
```

## Complexity Analysis

Expected O(1) per key, O(s) size and O(n + s) snapshot time and storage for n entries and s stripes.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.concurrentmap`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [ConcurrentMap.java](./src/main/java/com/systemdesign/concurrency/concurrentmap/ConcurrentMap.java) | Route per-key calls and assemble weakly consistent views |
| main | [ConcurrentMapDemo.java](./src/main/java/com/systemdesign/concurrency/concurrentmap/ConcurrentMapDemo.java) | Run the Design Concurrent HashMap example |
| main | [Segment.java](./src/main/java/com/systemdesign/concurrency/concurrentmap/Segment.java) | Guard one independently resizable table |
| test | [ConcurrentMapTest.java](./src/test/java/com/systemdesign/concurrency/concurrentmap/ConcurrentMapTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.concurrentmap.ConcurrentMapTest
java -cp "$classes" com.systemdesign.concurrency.concurrentmap.ConcurrentMapDemo
```

### Verified Output

```text
Passed 2 checks for ConcurrentMap
Factory calls = 1
```

## Concurrency and Thread Safety

Each stripe owns a separate hash table and read-write lock, so resizing stays local. A mapping function runs with that stripe locked and must avoid calling back into the map.

<details>
<summary>Review the implementation of Segment.access</summary>

```java
private <R> R access(Lock lock, Function<Map<K, V>, R> action) {
    lock.lock();
    try {
        return action.apply(table);
    } finally {
        lock.unlock();
    }
}
```

</details>

## Extensions

For an exact snapshot, take every read lock in stripe order and release in reverse. Writers then wait for the slowest copy.

## Test Coverage

- [x] `atomicFactory()` — Eighty contenders initialize a negative key once. A later conditional put preserves it.
- [x] `resizeAndIterate()` — An iterator retains eighty keys while removals empty the live segments.
