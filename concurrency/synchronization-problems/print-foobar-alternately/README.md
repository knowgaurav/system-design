# Print Foo Bar Alternately

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** Semaphore handoff · Ordering

Two workers must alternate callbacks for n pairs. Either worker may arrive first.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  Start bar first. Its gate is empty. Foo appends its token and opens the bar gate. Only after bar finishes can the second foo run.

**Trace the demo** · [FooBarDemo](./src/main/java/com/systemdesign/concurrency/foobar/FooBarDemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why start with only one permit?** | If both gates start open, bar can print before foo. |
| **Can a signal arrive too early?** | A semaphore keeps the permit even when its recipient has not started waiting. |

## Design Overview

```mermaid
flowchart TD
    N0["Foo permit"] --> N1["Print foo"] --> N2["Bar permit"] --> N3["Print bar"] --> N4["Return foo permit"]
    N4 --> N0
```

## Complexity Analysis

O(n) handoffs and O(1) coordination space.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.foobar`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [FooBar.java](./src/main/java/com/systemdesign/concurrency/foobar/FooBar.java) | Pass one permit between two print callbacks |
| main | [FooBarDemo.java](./src/main/java/com/systemdesign/concurrency/foobar/FooBarDemo.java) | Run the Print Foo Bar Alternately example |
| test | [FooBarTest.java](./src/test/java/com/systemdesign/concurrency/foobar/FooBarTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.foobar.FooBarTest
java -cp "$classes" com.systemdesign.concurrency.foobar.FooBarDemo
```

### Verified Output

```text
Passed 2 checks for FooBar
foobarfoobarfoobar
```

## Concurrency and Thread Safety

There is one permit in circulation, including a permit held during printing. A release publishes all preceding writes to the next successful acquire. These finite coordination examples assume nonblocking, successful callbacks and one caller per role. If one participant fails, cancel the group.

<details>
<summary>Review the implementation of FooBar.repeat</summary>

```java
private void repeat(Semaphore mine, Semaphore next, Runnable print) throws InterruptedException {
    for (int i = 0; i < n; i++) {
        mine.acquire();
        print.run();
        next.release();
    }
}
```

</details>

## Extensions

For three roles, place a third gate between bar and foo. Start only the first gate with a permit. A volatile flag would require polling.

## Test Coverage

- [x] `emptySequence()` — All roles return without printing for n = 0.
- [x] `competingWorkers()` — Compare every token against a sequential reference for small, odd, even and multi-digit ranges.
