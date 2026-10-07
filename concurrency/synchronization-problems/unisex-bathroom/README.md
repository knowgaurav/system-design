# Unisex Bathroom

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** Fair turnstile · Capacity

Admit up to a configured number of visitors from one group at a time.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  Two men enter. A woman reaches the front of the line. A third man now waits even with a free spot, allowing the room to drain.

**Trace the demo** · [UnisexBathroomDemo](./src/main/java/com/systemdesign/concurrency/unisexbathroom/UnisexBathroomDemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why use two synchronization objects?** | The queue fixes admission order while the occupancy monitor allows a departure to unblock its head. |
| **Why tolerate a free spot?** | Letting late arrivals bypass the front visitor can starve the other group. |

## Design Overview

```mermaid
flowchart TD
    N0["Join fair line"] --> N1["Wait for compatible space"] --> N2["Visit"] --> N3["Decrement occupancy"]
    N3 -->|Wake next entrant| N1
```

## Complexity Analysis

O(1) state per room plus O(w) queued visitors. At most one entrant waits on occupancy.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.unisexbathroom`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [UnisexBathroom.java](./src/main/java/com/systemdesign/concurrency/unisexbathroom/UnisexBathroom.java) | Order arrivals and track compatible occupancy |
| main | [UnisexBathroomDemo.java](./src/main/java/com/systemdesign/concurrency/unisexbathroom/UnisexBathroomDemo.java) | Run the Unisex Bathroom example |
| test | [UnisexBathroomTest.java](./src/test/java/com/systemdesign/concurrency/unisexbathroom/UnisexBathroomTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.unisexbathroom.UnisexBathroomTest
java -cp "$classes" com.systemdesign.concurrency.unisexbathroom.UnisexBathroomDemo
```

### Verified Output

```text
Passed 2 checks for UnisexBathroom
Completed visits = 24
```

## Concurrency and Thread Safety

The front visitor retains the fair line lock while waiting on the occupancy monitor. Visitors leaving need only the monitor. Visits run outside both locks.

<details>
<summary>Review the implementation of UnisexBathroom.enter</summary>

```java
private synchronized void enter(Group group) throws InterruptedException {
    while (inside == capacity || (inside > 0 && active != group)) wait();
    active = group;
    inside++;
}
```

</details>

## Extensions

For larger groups, reserve batches under one lock and wake the next batch on the last departure. Account for cancelled reservations.

## Test Coverage

- [x] `capacityAndExclusion()` — Occupancy stays at most three and no visitor observes the other group inside.
- [x] `failedVisit()` — A failed visitor gives up the only slot so the other group can enter.
