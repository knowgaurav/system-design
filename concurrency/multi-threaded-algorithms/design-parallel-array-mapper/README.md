# Design Parallel Array Mapper

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** Bounded workers · Failure propagation

Transform each element once and preserve input order on success. Return an empty array without creating workers for empty input.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  The worker assigned 1 may finish before the worker assigned 4. Both write to their original indices, so the result remains 16, 1, 9.

**Trace the demo** · [ParallelArrayMapperDemo](./src/main/java/com/systemdesign/concurrency/parallelarraymapper/ParallelArrayMapperDemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **What prevents duplicate work?** | A synchronized cursor issues each index once. Callbacks execute outside that monitor. |
| **Why avoid one future per element?** | A small set of workers bounds scheduling overhead, and each worker can request another index when its current callback ends. |

## Design Overview

```mermaid
flowchart TD
    N0["Claim index"] --> N1["Apply function"] --> N2["Write own slot"] --> N3["Join workers"] --> N4["Return or propagate"]
    N2 -->|Next index| N0
    N1 -->|First failure| F["Close assignment"] --> N3
```

## Complexity Analysis

O(n) claims plus callback costs, O(n) output and O(min(n, workers)) task storage.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.parallelarraymapper`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [ParallelArrayMapper.java](./src/main/java/com/systemdesign/concurrency/parallelarraymapper/ParallelArrayMapper.java) | Assign indices and join all workers before returning |
| main | [ParallelArrayMapperDemo.java](./src/main/java/com/systemdesign/concurrency/parallelarraymapper/ParallelArrayMapperDemo.java) | Run the Design Parallel Array Mapper example |
| test | [ParallelArrayMapperTest.java](./src/test/java/com/systemdesign/concurrency/parallelarraymapper/ParallelArrayMapperTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.parallelarraymapper.ParallelArrayMapperTest
java -cp "$classes" com.systemdesign.concurrency.parallelarraymapper.ParallelArrayMapperDemo
```

### Verified Output

```text
Passed 3 checks for ParallelArrayMapper
[16, 1, 9]
```

## Concurrency and Thread Safety

Claiming an index and recording the first failure share a monitor. Issued work finishes before the error is rethrown. Joining futures publishes all result writes.

<details>
<summary>Review the implementation of ParallelArrayMapper.map</summary>

```java
public int[] map(int[] values, int workers, IntUnaryOperator transform)
        throws InterruptedException, ExecutionException {
    if (workers < 1) throw new IllegalArgumentException();
    Objects.requireNonNull(transform);
    int[] result = new int[values.length];
    if (values.length == 0) return result;
    var jobs = new WorkIndex(values.length);
    int count = Math.min(values.length, workers);
    try (var pool = Executors.newFixedThreadPool(count)) {
        var tasks = new ArrayList<Callable<Void>>();
        for (int i = 0; i < count; i++) {
            tasks.add(() -> {
                for (int j = jobs.claim(); j >= 0; j = jobs.claim()) {
                    try {
                        result[j] = transform.applyAsInt(values[j]);
                    } catch (RuntimeException | Error failure) {
                        jobs.fail(failure);
                        break;
                    }
                }
                return null;
            });
        }
        for (var task : pool.invokeAll(tasks)) task.get();
    }
    jobs.rethrow();
    return result;
}
```

</details>

## Extensions

For cheap transformations claim ranges instead of individual indices. A large range increases the work already reserved when another worker fails.

## Test Coverage

- [x] `indexOwnership()` — Each of 200 callbacks runs once and its result lands in the original slot.
- [x] `firstFailureStopsClaims()` — A single worker stops at its first error and returns the original exception.
- [x] `emptyInput()` — An empty array invokes no callback.
