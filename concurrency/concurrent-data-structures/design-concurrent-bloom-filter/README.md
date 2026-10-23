# Design Concurrent Bloom Filter

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** Atomic bit sets · Exclusive reset

Represent possible membership with k probes in m bits. A negative answer rules out a completed insertion since the last reset.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  Insert pear, query it and clear. In a one-bit filter even an unrelated key appears present after one insertion.

**Trace the demo** · [ConcurrentBloomFilterDemo](./src/main/java/com/systemdesign/concurrency/concurrentbloomfilter/ConcurrentBloomFilterDemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Must all probes change atomically?** | Only completed inserts have the membership guarantee. Per-word atomic updates suffice between exclusive resets. |
| **Does the counter measure distinct keys?** | It counts completed additions, including duplicates. Shared bits cannot reliably identify duplicate inputs. |

## Design Overview

```mermaid
flowchart TD
    N0["Derive probes"] --> N1["Take shared access"] --> N2["Read or atomically set bits"] --> N3["Release shared access"]
    X["Clear"] --> W["Take exclusive access"] --> R["Reset words and count"]
```

## Complexity Analysis

O(length + k) expected work per key without retries, O(m/64) reset and word storage, O(1) count.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.concurrentbloomfilter`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [ConcurrentBloomFilter.java](./src/main/java/com/systemdesign/concurrency/concurrentbloomfilter/ConcurrentBloomFilter.java) | Update atomic words and exclude reset during reads and writes |
| main | [ConcurrentBloomFilterDemo.java](./src/main/java/com/systemdesign/concurrency/concurrentbloomfilter/ConcurrentBloomFilterDemo.java) | Run the Design Concurrent Bloom Filter example |
| test | [ConcurrentBloomFilterTest.java](./src/test/java/com/systemdesign/concurrency/concurrentbloomfilter/ConcurrentBloomFilterTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.concurrentbloomfilter.ConcurrentBloomFilterTest
java -cp "$classes" com.systemdesign.concurrency.concurrentbloomfilter.ConcurrentBloomFilterDemo
```

### Verified Output

```text
Passed 2 checks for ConcurrentBloomFilter
true
false
```

## Concurrency and Thread Safety

Atomic OR preserves other writes to the same word. Insertions and queries hold shared lifecycle access. Clear excludes both. Queries overlapping an unfinished add can see partial progress.

<details>
<summary>Review the implementation of ConcurrentBloomFilter.access</summary>

```java
private boolean access(String key, boolean insert) {
    long first = key.hashCode();
    long step = 1;
    for (int i = 0; i < key.length(); i++) step = step * 131 + key.charAt(i);
    step |= 1L;
    lifecycle.readLock().lock();
    try {
        for (int i = 0; i < probes; i++) {
            int bit = Math.floorMod(first + i * step, bits);
            long mask = 1L << (bit % 64);
            int index = bit / 64;
            if (insert) words.getAndUpdate(index, old -> old | mask);
            else if ((words.get(index) & mask) == 0) return false;
        }
        if (insert) additions.incrementAndGet();
        return true;
    } finally {
        lifecycle.readLock().unlock();
    }
}
```

</details>

## Extensions

Tune k near (m/n) ln 2 for n expected keys under uniform hashing. The illustrative double hashing can correlate probes. Measure false positives on your own key distribution.

## Test Coverage

- [x] `sharedWords()` — One hundred concurrent additions retain every required bit in a small shared array.
- [x] `resetAndFalsePositive()` — Force a collision with a one-bit filter, then check both membership and count after reset.
