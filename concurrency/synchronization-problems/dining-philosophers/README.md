# Dining Philosophers

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** Lock ordering · Deadlock prevention

Each diner must hold both adjacent forks throughout a meal. Non-neighbors can eat together.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  Diner 4 takes 0 before 4. Diner 0 also takes 0 first, so they cannot each hold one fork and wait for the other.

**Trace the demo** · [DiningPhilosophersDemo](./src/main/java/com/systemdesign/concurrency/diningphilosophers/DiningPhilosophersDemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Does ordering serialize every meal?** | Only adjacent diners share a fork. Diners 0 and 2 can eat at the same time with five seats. |
| **What if the second acquisition is interrupted?** | The outer finally releases the first fork. The inner finally runs only after successful acquisition. |

## Design Overview

```mermaid
flowchart TD
    N0["Choose lower fork"] --> N1["Lock higher fork"] --> N2["Eat"] --> N3["Unlock in reverse"]
    N0 -->|Higher fork interrupted| R["Release lower fork"]
```

## Complexity Analysis

O(1) work per meal outside waiting and O(n) locks.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.diningphilosophers`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [DiningPhilosophers.java](./src/main/java/com/systemdesign/concurrency/diningphilosophers/DiningPhilosophers.java) | Acquire both neighboring forks in global order |
| main | [DiningPhilosophersDemo.java](./src/main/java/com/systemdesign/concurrency/diningphilosophers/DiningPhilosophersDemo.java) | Run the Dining Philosophers example |
| test | [DiningPhilosophersTest.java](./src/test/java/com/systemdesign/concurrency/diningphilosophers/DiningPhilosophersTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.diningphilosophers.DiningPhilosophersTest
java -cp "$classes" com.systemdesign.concurrency.diningphilosophers.DiningPhilosophersDemo
```

### Verified Output

```text
Passed 2 checks for DiningPhilosophers
[1, 1, 1, 1, 1]
```

## Concurrency and Thread Safety

Every nested wait moves to a larger index. A cycle would require a decreasing edge. Fair fork queues reduce overtaking without guaranteeing a deadline.

<details>
<summary>Review the implementation of DiningPhilosophers.eat</summary>

```java
public void eat(int id, Runnable meal) throws InterruptedException {
    Objects.checkIndex(id, forks.length);
    int neighbor = (id + 1) % forks.length;
    var first = forks[Math.min(id, neighbor)];
    var second = forks[Math.max(id, neighbor)];
    first.lockInterruptibly();
    try {
        second.lockInterruptibly();
        try {
            meal.run();
        } finally {
            second.unlock();
        }
    } finally {
        first.unlock();
    }
}
```

</details>

## Extensions

An arbitrator can admit at most n minus one contenders. It centralizes admission and still requires releasing permits on failure.

## Test Coverage

- [x] `neighborsNeverOverlap()` — Five diners finish 500 meals. Each fork counter reaches one and never two.
- [x] `failedMealReleasesBoth()` — After an exception, a different diner can acquire the same pair.
