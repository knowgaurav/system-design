# Design Thread-Safe Cache with TTL

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** Per-key compute · Lazy expiry

Store values with individual positive lifetimes. An absent or expired key returns null. Close the cache to stop its maintenance task.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  Write a pass at tick 0 with lifetime 5. A lookup at tick 5 removes it even if the minute-based sweeper has never run.

**Trace the demo** · [ThreadSafeCacheDemo](./src/main/java/com/systemdesign/concurrency/threadsafecache/ThreadSafeCacheDemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Which clock represents a duration?** | A monotonic ticker measures elapsed time. Comparing by subtraction also accommodates wraparound for bounded lifetimes. |
| **Why keep two expiry paths?** | Lazy reads enforce freshness. Periodic cleanup frees abandoned keys. Size after a sweep is approximate during concurrent changes. |

## Design Overview

```mermaid
flowchart TD
    N0["Compute deadline"] --> N1["Publish immutable entry"] --> N2["Check on read"] --> N3["Return live value or evict"]
    N1 --> S["Background sweep"] --> R["Remove only observed expired entry"]
```

## Complexity Analysis

Expected O(1) get and put, O(n) sweep or size and O(n) space.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.threadsafecache`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [CacheEntry.java](./src/main/java/com/systemdesign/concurrency/threadsafecache/CacheEntry.java) | Keep each deadline together with its value |
| main | [ThreadSafeCache.java](./src/main/java/com/systemdesign/concurrency/threadsafecache/ThreadSafeCache.java) | Publish per-key deadlines and remove expired entries |
| main | [ThreadSafeCacheDemo.java](./src/main/java/com/systemdesign/concurrency/threadsafecache/ThreadSafeCacheDemo.java) | Run the Design Thread-Safe Cache with TTL example |
| test | [ThreadSafeCacheTest.java](./src/test/java/com/systemdesign/concurrency/threadsafecache/ThreadSafeCacheTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.threadsafecache.ThreadSafeCacheTest
java -cp "$classes" com.systemdesign.concurrency.threadsafecache.ThreadSafeCacheDemo
```

### Verified Output

```text
Passed 2 checks for ThreadSafeCache
valid
null
```

## Concurrency and Thread Safety

A lookup checks the clock within the key update. The sweeper removes only the entry it observed, protecting a concurrent replacement. Values themselves must be safe to share.

<details>
<summary>Review the implementation of ThreadSafeCache.sweep</summary>

```java
public void sweep() {
    entries.forEach((k, e) -> {
        if (!e.liveAt(clock.getAsLong())) entries.remove(k, e);
    });
}
```

</details>

## Extensions

For many long-lived entries, a delay queue avoids full scans. Include a version with each scheduled removal so an old deadline cannot remove a refresh.

## Test Coverage

- [x] `exactDeadline()` — At the first expiry tick only the second key remains live.
- [x] `refreshDuringSweep()` — Concurrent sweeps preserve the refreshed value and exactly one live mapping.
