# Design LRU Cache

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `HashMap`, `Doubly linked list`, `Sentinel nodes`, `synchronized`

`LRUCache` keeps one node per key. The map finds that node directly. The list places the most recently used node after `head` and the next eviction candidate before `tail`.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster lesson](https://algomaster.io/learn/low-level-design/design-lru-cache)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  At capacity two, insert A and B. Read A, then insert C. The order goes from B → A to A → B to C → A. B is evicted even though A was inserted first.

**Trace the demo** · [LRUCacheDemo](./src/main/java/com/systemdesign/lld/lrucache/LRUCacheDemo.java)

With capacity three, track each successful read as a move to the front. By the time the demo inserts `e`, the least recent key is `a`. Reading `a` returns `null`.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why store the key inside a node?** | Eviction starts at the tail. Its predecessor must supply the key to remove from the map in constant expected time. |
| **Why two links and two sentinels?** | Unlinking a known node takes two pointer writes. The first and last real nodes always have neighbors, including in a one-entry list. |
| **What changes on an overwrite?** | Replace the value and promote the existing node. The cache size stays constant and no other key is evicted. |
| **What does a miss return?** | `get` returns `null`. A stored null value is indistinguishable from a miss to the caller. |
| **What boundary does the demo assume?** | Capacity is positive. At zero, removing from an empty list returns `null` and the first insertion still proceeds. |

---

## Design Overview

The diagram summarizes the main Java types. Follow-up variants appear under [Extensions](#extensions).

```mermaid
classDiagram
    class LRUCache~K, V~ {
        -int capacity
        -Map~K, Node~ map
        -DoublyLinkedList~K, V~ list
        +get(K key) V
        +put(K key, V value) void
    }
    class DoublyLinkedList~K, V~ {
        -Node~K, V~ head
        -Node~K, V~ tail
        +addFirst(Node node) void
        +remove(Node node) void
        +moveToFront(Node node) void
        +removeLast() Node
    }
    class Node~K, V~ {
        K key
        V value
        Node prev
        Node next
    }
    LRUCache *-- DoublyLinkedList : recency order
    LRUCache o-- Node : key lookup
    DoublyLinkedList *-- Node : links
```

## Complexity Analysis

| Operation | Time | Extra space |
|---|---|---|
| `get` or `put` | Expected $O(1)$ for the hash lookup and a constant number of link changes | $O(1)$ per call |
| Store $N$ entries | $O(N)$ to populate on average | $O(N)$ nodes and map entries, plus two sentinels |

---

## Project Layout

```text
design-lru-cache/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/lrucache/
    │   ├── DoublyLinkedList.java  # Sentinels and recency order
    │   ├── LRUCache.java          # Key lookup, promotion and eviction
    │   ├── LRUCacheDemo.java      # Run the course scenarios
    │   └── Node.java              # Key, value and neighbor links
    └── test/java/com/systemdesign/lld/lrucache/
        └── LruCacheTest.java      # Read promotion, overwrite and eviction
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| Main | [DoublyLinkedList.java](./src/main/java/com/systemdesign/lld/lrucache/DoublyLinkedList.java) · [LRUCache.java](./src/main/java/com/systemdesign/lld/lrucache/LRUCache.java) · [LRUCacheDemo.java](./src/main/java/com/systemdesign/lld/lrucache/LRUCacheDemo.java) · [Node.java](./src/main/java/com/systemdesign/lld/lrucache/Node.java) |
| Local test | [LruCacheTest.java](./src/test/java/com/systemdesign/lld/lrucache/LruCacheTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-lru-cache#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-lru-cache#5-run-and-test)

The public cache operations are `get` and `put`. The list’s `remove` method is an internal step in promotion.

From this folder, run the local check for **read promotion, overwrite and eviction** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.lrucache.LruCacheTest
java -cp "$classes" com.systemdesign.lld.lrucache.LRUCacheDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Read promotion, overwrite and eviction

=== LRU Cache Demo ===

1. Adding items to cache (capacity = 3)
   put('a', 1)
   put('b', 2)
   put('c', 3)
   Cache state: {a=1, b=2, c=3}

2. Accessing 'a' makes it most recently used
   get('a') = 1
   Order now: b (LRU) -> c -> a (MRU)

3. Adding 'd' should evict 'b' (the LRU item)
   put('d', 4)
   get('b') = null (null means evicted)

4. Verifying other items still accessible
   get('c') = 3
   get('a') = 1
   get('d') = 4

5. Updating existing key
   put('c', 30) - updates value and marks as MRU
   get('c') = 30

6. Adding 'e' should evict 'a' (now the LRU)
   put('e', 5)
   get('a') = null (null means evicted)
   get('d') = 4

=== Demo Complete ===
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-lru-cache#6-concurrency-and-thread-safety)

Both public operations take the cache instance monitor. A hit rewires links, so even two readers can conflict. Striping increases throughput at the cost of a separate recency order in each stripe.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
public synchronized void put(K key, V value) {
    if (map.containsKey(key)) {
        Node<K, V> node = map.get(key);
        node.value = value;
        list.moveToFront(node);
    } else {
        if (map.size() == capacity) {
            Node<K, V> lru = list.removeLast();
            if (lru != null) {
                map.remove(lru.key);
            }
        }
        Node<K, V> newNode = new Node<>(key, value);
        list.addFirst(newNode);
        map.put(key, newNode);
    }
}
```

```java
public class StripedLRUCache<K, V> {
    private final LRUCache<K, V>[] shards;

    @SuppressWarnings("unchecked")
    public StripedLRUCache(int shardCount, int perShardCapacity) {
        shards = new LRUCache[shardCount];
        for (int i = 0; i < shardCount; i++) {
            shards[i] = new LRUCache<>(perShardCapacity);
        }
    }

    private LRUCache<K, V> shardFor(K key) {
        int index = (key.hashCode() & 0x7fffffff) % shards.length;
        return shards[index];
    }

    public V get(K key) { return shardFor(key).get(key); }
    public void put(K key, V value) { shardFor(key).put(key, value); }
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-lru-cache#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Per-Entry TTL Expiry</summary>

```java
class Node<K, V> {
    K key;
    V value;
    long expiryAtMillis;
    Node<K, V> prev;
    Node<K, V> next;
}

public synchronized V get(K key) {
    Node<K, V> node = map.get(key);
    if (node == null) {
        return null;
    }
    if (System.currentTimeMillis() >= node.expiryAtMillis) {
        list.remove(node);
        map.remove(key);
        return null;
    }
    list.moveToFront(node);
    return node.value;
}
```

</details>

<details>
<summary>Weight-Based (Size-Aware) Eviction</summary>

```java
private long maxWeight;
private long currentWeight;

public synchronized void put(K key, V value, long weight) {
    if (map.containsKey(key)) {
        Node<K, V> node = map.get(key);
        currentWeight += weight - node.weight;
        node.value = value;
        node.weight = weight;
        list.moveToFront(node);
    } else {
        Node<K, V> newNode = new Node<>(key, value, weight);
        list.addFirst(newNode);
        map.put(key, newNode);
        currentWeight += weight;
    }

    while (currentWeight > maxWeight) {
        Node<K, V> lru = list.removeLast();
        if (lru == null) break;
        map.remove(lru.key);
        currentWeight -= lru.weight;
    }
}
```

</details>

<details>
<summary>Hit and Miss Metrics</summary>

```java
private long hits;
private long misses;

public synchronized V get(K key) {
    Node<K, V> node = map.get(key);
    if (node == null) {
        misses++;
        return null;
    }
    hits++;
    list.moveToFront(node);
    return node.value;
}

public synchronized double hitRatio() {
    long total = hits + misses;
    return total == 0 ? 0.0 : (double) hits / total;
}
```

</details>
