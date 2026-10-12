# Print in Order

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** CountDownLatch · Publication

Run three callbacks in order with one invocation per role and arbitrary scheduling.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  Submit third, second and first. Even if first finishes before second starts, the first latch stays open.

**Trace the demo** · [PrintInOrderDemo](./src/main/java/com/systemdesign/concurrency/printinorder/PrintInOrderDemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **What happens if a callback fails?** | Its successor latch stays closed. The caller must cancel dependent workers or start a fresh batch. |
| **Why two latches?** | A single countdown of two gives the last worker a gate but leaves the first two unordered. |

## Design Overview

```mermaid
flowchart TD
    N0["First"] --> N1["Open first latch"] --> N2["Second"] --> N3["Open second latch"] --> N4["Third"]
    N2 -->|Interrupted before admission| I["Exit without opening next latch"]
```

## Complexity Analysis

O(1) time excluding blocking and O(1) space.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.printinorder`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [PrintInOrder.java](./src/main/java/com/systemdesign/concurrency/printinorder/PrintInOrder.java) | Open the two one-shot gates in callback order |
| main | [PrintInOrderDemo.java](./src/main/java/com/systemdesign/concurrency/printinorder/PrintInOrderDemo.java) | Run the Print in Order example |
| test | [PrintInOrderTest.java](./src/test/java/com/systemdesign/concurrency/printinorder/PrintInOrderTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.printinorder.PrintInOrderTest
java -cp "$classes" com.systemdesign.concurrency.printinorder.PrintInOrderDemo
```

### Verified Output

```text
Passed 2 checks for PrintInOrder
123
```

## Concurrency and Thread Safety

An interrupted await exits before printing or releasing the next stage. Each latch publishes the completed callback to its successor. These finite coordination examples assume nonblocking, successful callbacks and one caller per role. If one participant fails, cancel the group.

<details>
<summary>Review the implementation of PrintInOrder.second</summary>

```java
public void second(Runnable action) throws InterruptedException {
    firstDone.await();
    action.run();
    secondDone.countDown();
}
```

</details>

## Extensions

Create a fresh instance per batch. A resettable generation needs an additional rule to prevent late arrivals from entering the next batch.

## Test Coverage

- [x] `reverseSubmission()` — Reverse-submitted callbacks produce 123 on every trial.
- [x] `interruptedWait()` — An interrupted second stage exits before invoking its callback.
