# Fizz Buzz Multithreaded

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** Monitor · Predicate dispatch

Four workers share the increasing sequence. Exactly one callback owns each number.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  At 14 the number worker prints. At 15 both divisibility bits are set, so fizzbuzz alone runs. At 16 the number worker takes over again.

**Trace the demo** · [FizzBuzzDemo](./src/main/java/com/systemdesign/concurrency/fizzbuzz/FizzBuzzDemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **How do you handle a multiple of fifteen?** | Both bits are set, selecting a fourth role without a second print. |
| **Why wake everyone?** | A single notification can pick an ineligible worker, leaving the owner asleep. The final broadcast lets every role terminate. |

## Design Overview

```mermaid
flowchart TD
    N0["Inspect counter"] --> N1["Match both divisibility bits"] --> N2["Emit once"] --> N3["Advance and notify"]
    N1 -->|Other role| W["Wait and recheck"] --> N0
    N3 -->|More work| N0
```

## Complexity Analysis

O(n) work with four fixed workers and O(1) shared state.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.fizzbuzz`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [FizzBuzz.java](./src/main/java/com/systemdesign/concurrency/fizzbuzz/FizzBuzz.java) | Select one of four callbacks for the current counter |
| main | [FizzBuzzDemo.java](./src/main/java/com/systemdesign/concurrency/fizzbuzz/FizzBuzzDemo.java) | Run the Fizz Buzz Multithreaded example |
| test | [FizzBuzzTest.java](./src/test/java/com/systemdesign/concurrency/fizzbuzz/FizzBuzzTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.fizzbuzz.FizzBuzzTest
java -cp "$classes" com.systemdesign.concurrency.fizzbuzz.FizzBuzzDemo
```

### Verified Output

```text
Passed 2 checks for FizzBuzz
1 2 fizz 4 buzz fizz 7 8 fizz buzz 11 fizz 13 14 fizzbuzz 16
```

## Concurrency and Thread Safety

The monitor serializes selection, printing and advancement. Every wakeup checks the upper bound as well as ownership. These finite coordination examples assume nonblocking, successful callbacks and one caller per role. If one participant fails, cancel the group.

<details>
<summary>Review the implementation of FizzBuzz.emit</summary>

```java
private synchronized void emit(int owner, IntConsumer print) throws InterruptedException {
    while (current <= n) {
        while (current <= n && role() != owner) wait();
        if (current > n) return;
        print.accept((int) current++);
        notifyAll();
    }
}
```

</details>

## Extensions

Separate conditions let the controller wake only the next owner. They require explicit termination signals for roles with no turns left.

## Test Coverage

- [x] `emptySequence()` — All roles return without printing for n = 0.
- [x] `competingWorkers()` — Compare every token against a sequential reference for small, odd, even and multi-digit ranges.
