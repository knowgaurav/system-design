# Multi-threaded Merge Sort

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** Fork/join · Disjoint ranges

Sort an integer array in place using a bounded fork/join pool, configurable leaf size and one shared scratch array.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  Split the seven demo values into ranges of three and four. Sort each side down to leaves, then merge their sorted runs into the same seven slots.

**Trace the demo** · [ParallelMergeSortDemo](./src/main/java/com/systemdesign/concurrency/parallelmergesort/ParallelMergeSortDemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why share one temporary array?** | Disjoint ranges avoid concurrent writes to the same location, and sharing avoids allocating a buffer for every merge. |
| **Why use a cutoff?** | Forking for individual comparisons costs more than sorting small contiguous ranges locally. The demo uses tiny leaves to expose splitting. |

## Design Overview

```mermaid
flowchart TD
    N0["Split range"] --> N1["Sort children concurrently"] --> N2["Join both"] --> N3["Merge through scratch"] --> N4["Copy back"]
    N0 -->|Small range| L["Sort leaf locally"]
```

## Complexity Analysis

O(n log n) work, O(n) span for a fixed cutoff, O(n) auxiliary array and O(log n) recursion depth.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.parallelmergesort`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [ParallelMergeSort.java](./src/main/java/com/systemdesign/concurrency/parallelmergesort/ParallelMergeSort.java) | Allocate the shared scratch range and invoke the root sort |
| main | [ParallelMergeSortDemo.java](./src/main/java/com/systemdesign/concurrency/parallelmergesort/ParallelMergeSortDemo.java) | Run the Multi-threaded Merge Sort example |
| main | [SortTask.java](./src/main/java/com/systemdesign/concurrency/parallelmergesort/SortTask.java) | Split and merge one half-open range |
| test | [ParallelMergeSortTest.java](./src/test/java/com/systemdesign/concurrency/parallelmergesort/ParallelMergeSortTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.parallelmergesort.ParallelMergeSortTest
java -cp "$classes" com.systemdesign.concurrency.parallelmergesort.ParallelMergeSortDemo
```

### Verified Output

```text
Passed 2 checks for ParallelMergeSort
[-1, 0, 2, 4, 4, 7, 8]
```

## Concurrency and Thread Safety

Sibling tasks own disjoint half-open ranges in both arrays. The parent joins both children before reading their output. Callers must give the invocation exclusive access to its array.

<details>
<summary>Review the implementation of SortTask.compute</summary>

```java
protected void compute() {
    if (hi - lo <= cutoff) {
        Arrays.sort(values, lo, hi);
        return;
    }
    int mid = lo + (hi - lo) / 2;
    invokeAll(new SortTask(values, scratch, lo, mid, cutoff),
              new SortTask(values, scratch, mid, hi, cutoff));
    if (values[mid - 1] <= values[mid]) return;
    int left = lo;
    int right = mid;
    for (int dest = lo; dest < hi; dest++) {
        boolean takeLeft = right == hi || (left < mid && values[left] <= values[right]);
        scratch[dest] = takeLeft ? values[left++] : values[right++];
    }
    System.arraycopy(scratch, lo, values, lo, hi - lo);
}
```

</details>

## Extensions

The final sequential merge limits speedup. Partition the larger run around a pivot and binary-search its rank in the other run to assign disjoint output intervals.

## Test Coverage

- [x] `matchesJdkSort()` — Seeded inputs across the cutoff match the JDK ordering, including negative and duplicate values.
- [x] `independentSorts()` — Six simultaneous invocations isolate their scratch buffers and preserve integer extremes.
