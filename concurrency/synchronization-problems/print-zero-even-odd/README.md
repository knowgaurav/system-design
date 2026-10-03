# Print Zero Even Odd

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** Semaphores · Parity dispatch

Three workers print zero before each integer from 1 through n.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  For n = 5, the zero worker hands off to odd, even, odd, even and odd. The even worker leaves after printing 4.

**Trace the demo** · [ZeroEvenOddDemo](./src/main/java/com/systemdesign/concurrency/zeroevenodd/ZeroEvenOddDemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Who decides the next number role?** | The zero worker knows the upcoming index. Both number workers return control to it. |
| **Why count odd and even separately?** | An odd bound gives the odd worker one extra turn. Equal loop lengths would drop a number or strand a worker. |

## Design Overview

```mermaid
flowchart TD
    N0["Print zero"] --> N1["Select parity"] --> N2["Print matching integer"] --> N3["Release zero"]
    N3 -->|More numbers| N0
```

## Complexity Analysis

O(n) time and O(1) coordination space for three roles.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.zeroevenodd`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [ZeroEvenOdd.java](./src/main/java/com/systemdesign/concurrency/zeroevenodd/ZeroEvenOdd.java) | Dispatch the next integer to the appropriate parity worker |
| main | [ZeroEvenOddDemo.java](./src/main/java/com/systemdesign/concurrency/zeroevenodd/ZeroEvenOddDemo.java) | Run the Print Zero Even Odd example |
| test | [ZeroEvenOddTest.java](./src/test/java/com/systemdesign/concurrency/zeroevenodd/ZeroEvenOddTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.zeroevenodd.ZeroEvenOddTest
java -cp "$classes" com.systemdesign.concurrency.zeroevenodd.ZeroEvenOddDemo
```

### Verified Output

```text
Passed 2 checks for ZeroEvenOdd
0102030405
```

## Concurrency and Thread Safety

Only zero can grant a number permit. Every completed number restores permission to print one zero. These finite coordination examples assume nonblocking, successful callbacks and one caller per role. If one participant fails, cancel the group.

<details>
<summary>Review the implementation of ZeroEvenOdd.zero</summary>

```java
public void zero(IntConsumer print) throws InterruptedException {
    for (long value = 1; value <= n; value++) {
        zeros.acquire();
        print.accept(0);
        (value % 2 == 0 ? evens : odds).release();
    }
}
```

</details>

## Extensions

To support k residues, create a gate per residue and advance each number worker by k. A single condition would have to wake and recheck several roles.

## Test Coverage

- [x] `emptySequence()` — All roles return without printing for n = 0.
- [x] `competingWorkers()` — Compare every token against a sequential reference for small, odd, even and multi-digit ranges.
