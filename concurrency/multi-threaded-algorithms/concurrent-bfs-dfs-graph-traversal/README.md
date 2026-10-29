# Concurrent BFS/DFS Graph Traversal

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** Level barriers · Work stealing

Visit each reachable integer vertex once in a directed unweighted graph. BFS reports shortest distances. Parallel DFS reports reachability. Visitors must be thread-safe.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  In the demo 2 and 3 both discover 4. Only one wins its claim at depth two. The edge from 4 back to 1 ends the search because 1 already has distance zero.

**Trace the demo** · [GraphTraversalDemo](./src/main/java/com/systemdesign/concurrency/graphtraversal/GraphTraversalDemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Can DFS determine shortest distances using first discovery?** | A deeper branch may win the first claim. Only the level-synchronous search uses discovery depth as distance. |
| **Why is a concurrent FIFO alone insufficient for BFS?** | A slow worker might still be expanding a short path while faster workers claim the same target via a longer path. The level barrier rules this out. |

## Design Overview

```mermaid
flowchart TD
    N0["Claim source"] --> N1["Expand current frontier"] --> N2["Atomically claim neighbors"] --> N3["Join level"] --> N4["Advance frontier"]
    N4 -->|Nonempty| N1
    N0 -->|DFS| D["Push or fork claimed child"] --> E["Join branches"]
```

## Complexity Analysis

O(V + E) expected work and graph copy space, O(V) auxiliary storage for reachable vertices. BFS synchronizes once per level.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.graphtraversal`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [ExploreTask.java](./src/main/java/com/systemdesign/concurrency/graphtraversal/ExploreTask.java) | Explore a local stack and fork selected branches |
| main | [GraphTraversal.java](./src/main/java/com/systemdesign/concurrency/graphtraversal/GraphTraversal.java) | Coordinate BFS levels and start parallel depth-first exploration |
| main | [GraphTraversalDemo.java](./src/main/java/com/systemdesign/concurrency/graphtraversal/GraphTraversalDemo.java) | Run the Concurrent BFS/DFS Graph Traversal example |
| test | [GraphTraversalTest.java](./src/test/java/com/systemdesign/concurrency/graphtraversal/GraphTraversalTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.graphtraversal.GraphTraversalTest
java -cp "$classes" com.systemdesign.concurrency.graphtraversal.GraphTraversalDemo
```

### Verified Output

```text
Passed 3 checks for GraphTraversal
BFS distances = {1=0, 2=1, 3=1, 4=2}
DFS reachable = [1, 2, 3, 4]
```

## Concurrency and Thread Safety

BFS joins every task in a level before dispatching the next. DFS claims vertices before pushing or forking them. Independent branches may interleave and cannot promise sequential preorder.

<details>
<summary>Review the implementation of GraphTraversal.bfs</summary>

```java
public Map<Integer, Integer> bfs(int source, IntConsumer visit)
        throws InterruptedException, ExecutionException {
    var distance = new ConcurrentHashMap<Integer, Integer>();
    distance.put(source, 0);
    List<Integer> frontier = List.of(source);
    try (var pool = Executors.newFixedThreadPool(workers)) {
        while (!frontier.isEmpty()) {
            var next = new ConcurrentLinkedQueue<Integer>();
            var jobs = new ArrayList<Callable<Void>>();
            var level = frontier;
            for (int i = 0; i < Math.min(workers, level.size()); i++) {
                int first = i;
                jobs.add(() -> {
                    for (int j = first; j < level.size(); j += workers) {
                        int node = level.get(j);
                        visit.accept(node);
                        int depth = distance.get(node) + 1;
                        for (int child : graph.getOrDefault(node, List.of())) {
                            if (distance.putIfAbsent(child, depth) == null) next.add(child);
                        }
                    }
                    return null;
                });
            }
            // Do not expand any depth d+1 vertex until all depth d work has finished.
            for (var result : pool.invokeAll(jobs)) result.get();
            frontier = List.copyOf(next);
        }
    }
    return Map.copyOf(distance);
}
```

</details>

## Extensions

For dense IDs, replace the visited set with an atomic bitmap. A long chain offers little parallelism, so DFS uses an explicit stack and only forks when there is sibling work.

## Test Coverage

- [x] `diamondCycleAndShortcut()` — Repeated edges, a cycle and a longer alternative route preserve minimum distances and one visit per vertex.
- [x] `deepChainAndIsolatedSource()` — DFS reaches 10,001 vertices along a chain. An isolated BFS source has distance zero.
- [x] `sameLevelParallelism()` — Two siblings rendezvous in the visitor, proving overlapping work in a single level.
