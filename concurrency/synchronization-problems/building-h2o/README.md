# Building H2O Molecule

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** Monitor · Group admission

Release atoms in groups of two hydrogen and one oxygen. This implementation chooses HHO for every valid triple.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  An oxygen arrives first and parks. One hydrogen still leaves a shortage. The second opens a batch of three, with oxygen assigned the last slot.

**Trace the demo** · [H2ODemo](./src/main/java/com/systemdesign/concurrency/h2o/H2ODemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **When can the first hydrogen proceed?** | Two hydrogen calls and one oxygen call must have arrived. Check availability before the first release. |
| **Is a ratio enough?** | A global ratio allows HHHHOO. Checking each consecutive triple catches that bug. |

## Design Overview

```mermaid
flowchart TD
    N0["Count arrivals"] --> N1["Reserve a triple"] --> N2["Release two hydrogen"] --> N3["Release oxygen"] --> N4["Reopen gate"]
    N0 -->|Incomplete| W["Wait for arrivals"] --> N0
    N4 --> N0
```

## Complexity Analysis

O(1) shared counters and O(w) possible wakeups per atom with w waiters.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.h2o`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [H2O.java](./src/main/java/com/systemdesign/concurrency/h2o/H2O.java) | Reserve a complete triple and gate atom release |
| main | [H2ODemo.java](./src/main/java/com/systemdesign/concurrency/h2o/H2ODemo.java) | Run the Building H2O Molecule example |
| test | [H2OTest.java](./src/test/java/com/systemdesign/concurrency/h2o/H2OTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.h2o.H2OTest
java -cp "$classes" com.systemdesign.concurrency.h2o.H2ODemo
```

### Verified Output

```text
Passed 3 checks for H2O
HHOHHOHHO
```

## Concurrency and Thread Safety

Counts include waiting calls. The remaining slots guard the current molecule against interleaving. Assume balanced arrivals and successful callbacks. Interrupting a required member needs a replacement.

<details>
<summary>Review the implementation of H2O.bond</summary>

```java
private synchronized void bond(boolean hydrogen, Runnable release) throws InterruptedException {
    if (hydrogen) hydrogenWaiting++;
    else oxygenWaiting++;
    try {
        while (true) {
            if (remaining == 0 && hydrogenWaiting >= 2 && oxygenWaiting >= 1) {
                remaining = 3;
                // Oxygen may open the batch while both hydrogens are asleep.
                notifyAll();
            }
            if (remaining > 0 && hydrogen == (remaining > 1)) break;
            wait();
        }
        release.run();
        remaining--;
    } finally {
        if (hydrogen) hydrogenWaiting--;
        else oxygenWaiting--;
        notifyAll();
    }
}
```

</details>

## Extensions

FIFO tickets per species would limit overtaking. The simpler monitor makes no promise about which hydrogen wins.

## Test Coverage

- [x] `balancedGroups()` — Verify 60 consecutive triples with 180 simultaneous participants.
- [x] `oneMolecule()` — The smallest balanced input terminates after two H callbacks and one O callback.
- [x] `oxygenArrivesLast()` — Force both hydrogen threads into wait before oxygen opens the batch. Neither may be left asleep.
