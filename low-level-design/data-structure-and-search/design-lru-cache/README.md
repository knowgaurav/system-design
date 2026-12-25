# Design LRU Cache

> **Track:** Low-Level Design · **Stack:** Java 25 · **Key Concepts:** `SRP`, `HashMap + Doubly Linked List`, `O(1) Operations`, `Sentinel Nodes`, `synchronized`

An interview-ready **Least Recently Used (LRU) Cache** in Java 25 structured around Single Responsibility Principle (SRP) across three focused classes — `Node`, `DoublyLinkedList`, and `LruCache` — with $O(1)$ `get`, `put`, and `remove` and thread safety via a private `synchronized` monitor lock.

← [Back to Low-Level Design](../../README.md)

---

## Design Overview

```mermaid
classDiagram
    class Node~K, V~ {
        ~K key
        ~V value
        ~Node~K, V~ prev
        ~Node~K, V~ next
    }

    class DoublyLinkedList~K, V~ {
        -Node~K, V~ head
        -Node~K, V~ tail
        ~addToFront(Node~K, V~ node) void
        ~remove(Node~K, V~ node) void
        ~moveToFront(Node~K, V~ node) void
        ~removeLast() Node~K, V~
        ~clear() void
    }

    class LruCache~K, V~ {
        -int capacity
        -Map~K, Node~ map
        -DoublyLinkedList~K, V~ order
        -Object lock
        +get(K key) V
        +put(K key, V value) void
        +remove(K key) V
        +size() int
        +capacity() int
        +clear() void
    }

    LruCache *-- DoublyLinkedList : recency order
    LruCache o-- Node : HashMap index
    DoublyLinkedList o-- Node : links MRU to LRU
```

### Single Responsibility Breakdown
- **`Node<K, V>`** — Holds a single cache entry (`key`, `value`) and its `prev`/`next` links.
- **`DoublyLinkedList<K, V>`** — Owns all sentinel-bounded pointer manipulation (`addToFront`, `remove`, `moveToFront`, `removeLast`, `clear`) in $O(1)$ without null-boundary checks.
- **`LruCache<K, V>`** — Coordinates capacity limits, $O(1)$ key lookup via `HashMap<K, Node<K, V>>`, eviction, and synchronization via `synchronized (lock)`.

---

## Complexity

| Operation | Time | Space |
|---|---|---|
| `get(key)` | $O(1)$ amortized | $O(1)$ |
| `put(key, value)` | $O(1)$ amortized | $O(1)$ |
| `remove(key)` | $O(1)$ amortized | $O(1)$ |
| Total | — | $O(\text{capacity})$ |

---

## Interview Trade-offs & Follow-ups

| Question / Decision | Answer / Choice Made | Why It Matters in an Interview |
|---|---|---|
| **Why not `java.util.LinkedList`?** | Custom `Node` + `DoublyLinkedList` | `java.util.LinkedList.remove(key)` is **$O(n)$** because it hides internal node references and must scan the list. Storing `Node<K, V>` in the `HashMap` keeps removal and promotion strictly **$O(1)$**. |
| **Why not `LinkedHashMap`?** | Explicit `HashMap` + `DoublyLinkedList` | `LinkedHashMap(cap, 0.75f, true)` + `removeEldestEntry` is great in production and worth mentioning, but interviewers expect you to implement the $O(1)$ doubly linked list operations yourself. |
| **Why `synchronized` instead of `ReadWriteLock`?** | Private `synchronized (lock)` | A `ReadWriteLock` is **unsafe** for LRU because `get()` mutates the linked list on every hit. `synchronized` is simple, atomic, and virtual-thread friendly in Java 25 (JEP 491). |
| **How to scale under heavy multi-core contention?** | Mention as follow-up | Partition keys across $N$ independent LRU shards (striped locking by `hash(key) % N`) or batch recency updates via ring buffers (as in Caffeine), trading exact global LRU for higher throughput. |
| **How to support TTL or LFU later?** | Mention as follow-up | Add `expiresAt` to `Node` for lazy TTL expiration on `get`/`put`, or extract an eviction policy interface once multiple policies (LRU, LFU, FIFO) are actually needed. |

---

## Project Layout

```text
design-lru-cache/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/lrucache/
    │   ├── Node.java              # Entry payload and prev/next links
    │   ├── DoublyLinkedList.java  # Sentinel-bounded O(1) recency list
    │   └── LruCache.java          # HashMap + DoublyLinkedList + synchronized coordination
    └── test/java/com/systemdesign/lld/lrucache/
        └── LruCacheTest.java      # Edge-case + 16-virtual-thread concurrency tests
```

---

## Quickstart

From this directory (`low-level-design/data-structure-and-search/design-lru-cache/`):

```bash
javac -Xlint:all -Werror -d out \
  src/main/java/com/systemdesign/lld/lrucache/*.java \
  src/test/java/com/systemdesign/lld/lrucache/*.java

java -cp out com.systemdesign.lld.lrucache.LruCacheTest
```

### Verified Output

```text
Running LruCacheTest...
  [PASS] basicPutAndGet
  [PASS] evictsLeastRecentlyUsed
  [PASS] getPromotesRecency
  [PASS] updateExistingKeyPromotesWithoutEviction
  [PASS] capacityOneBoundary
  [PASS] removeFreesSlot
  [PASS] clearResetsCache
  [PASS] invalidArguments
  [PASS] concurrentAccessStress

Results: 9 passed, 0 failed
```

---

## References

- [Java `LinkedHashMap` (JDK 25 API)](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/LinkedHashMap.html) — Built-in access-order map alternative
- [JEP 491: Synchronize Virtual Threads without Pinning](https://openjdk.org/jeps/491) — Why `synchronized` works cleanly with virtual threads on Java 24/25
- [Caffeine Cache Design](https://github.com/ben-manes/caffeine/wiki/Design) — High-throughput production caching follow-up
