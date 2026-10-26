# Design Thread-Safe Trie

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** Read-write lock · Prefix pruning

Store distinct case-sensitive words. Support exact lookup, prefix testing, deletion and sorted prefix snapshots.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  Insert car, cart and cat. Deleting car clears its terminal flag. The t edge still leads to cart, so the shared path survives.

**Trace the demo** · [ConcurrentTrieDemo](./src/main/java/com/systemdesign/concurrency/concurrenttrie/ConcurrentTrieDemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **When does pruning stop?** | Stop on the first terminal node or live child. Removing either could erase another word. |
| **Why keep a terminal flag?** | A path to car may only represent the beginning of cart. Following edges alone cannot answer exact membership. |

## Design Overview

```mermaid
flowchart TD
    N0["Follow prefix"] --> N1["Check terminal or descend"] --> N2["Collect sorted matches"] --> N3["Return snapshot"]
    N0 -->|Write lock| W["Update terminal flag"] --> R["Prune unused edges on delete"]
```

## Complexity Analysis

For fixed alphabets O(m) lookup and updates on m characters, O(m) delete scratch, O(nodes visited + output length) listing beyond the prefix and O(total characters) storage.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.concurrenttrie`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [ConcurrentTrie.java](./src/main/java/com/systemdesign/concurrency/concurrenttrie/ConcurrentTrie.java) | Coordinate searches, updates and path pruning |
| main | [ConcurrentTrieDemo.java](./src/main/java/com/systemdesign/concurrency/concurrenttrie/ConcurrentTrieDemo.java) | Run the Design Thread-Safe Trie example |
| main | [TrieNode.java](./src/main/java/com/systemdesign/concurrency/concurrenttrie/TrieNode.java) | Maintain sorted edges and collect terminal paths |
| test | [ConcurrentTrieTest.java](./src/test/java/com/systemdesign/concurrency/concurrenttrie/ConcurrentTrieTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.concurrenttrie.ConcurrentTrieTest
java -cp "$classes" com.systemdesign.concurrency.concurrenttrie.ConcurrentTrieDemo
```

### Verified Output

```text
Passed 2 checks for ConcurrentTrie
[cart, cat]
```

## Concurrency and Thread Safety

A writer owns the entire update, including path pruning and size changes. A reader holds a shared lock through collection and returns an immutable list.

<details>
<summary>Review the implementation of ConcurrentTrie.delete</summary>

```java
public boolean delete(String word) {
    gate.writeLock().lock();
    try {
        var path = new ArrayList<TrieNode>();
        path.add(root);
        for (int i = 0; i < word.length(); i++) {
            var next = path.getLast().children.get(word.charAt(i));
            if (next == null) return false;
            path.add(next);
        }
        if (!path.getLast().terminal) return false;
        path.getLast().terminal = false;
        size--;
        for (int i = word.length(); i > 0; i--) {
            var child = path.get(i);
            if (child.terminal || !child.children.isEmpty()) break;
            path.get(i - 1).children.remove(word.charAt(i - 1));
        }
        return true;
    } finally {
        gate.writeLock().unlock();
    }
}
```

</details>

## Extensions

For read-heavy workloads, publish an immutable root after path copying. The current recursive listing assumes word lengths fit the Java stack.

## Test Coverage

- [x] `sharedPrefixes()` — One hundred inserts create fifty words. Concurrent deletions preserve the remaining odd suffixes.
- [x] `pruneAndSnapshot()` — Removing a prefix leaves its longer word intact. An earlier result survives both deletions.
