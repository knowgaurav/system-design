# Santa Claus Problem

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** Batch selection · Priority

Santa serves nine reindeer or three elves per visit. Reindeer win when both groups are ready at selection time.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  Three elves queue first. Nine reindeer join before service. Their tickets finish first, then the three elves receive help together.

**Trace the demo** · [SantaClausDemo](./src/main/java/com/systemdesign/concurrency/santaclaus/SantaClausDemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **How do late elves avoid joining a meeting in progress?** | The selected tickets leave the queue before Santa starts the meeting. |
| **Does priority preempt an elf meeting?** | No. Priority applies at the next selection. Continuous full reindeer batches can starve elves. |

## Design Overview

```mermaid
flowchart TD
    N0["Queue tickets"] --> N1["Await a complete group"] --> N2["Prefer nine reindeer"] --> N3["Serve selected batch"] --> N4["Complete tickets"]
    N1 -->|Only three elves ready| N3
```

## Complexity Analysis

O(1) per arrival and fixed batch, with O(w) space for waiting participants.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.santaclaus`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [SantaClaus.java](./src/main/java/com/systemdesign/concurrency/santaclaus/SantaClaus.java) | Prioritize complete groups and resolve individual tickets |
| main | [SantaClausDemo.java](./src/main/java/com/systemdesign/concurrency/santaclaus/SantaClausDemo.java) | Run the Santa Claus Problem example |
| test | [SantaClausTest.java](./src/test/java/com/systemdesign/concurrency/santaclaus/SantaClausTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.santaclaus.SantaClausTest
java -cp "$classes" com.systemdesign.concurrency.santaclaus.SantaClausDemo
```

### Verified Output

```text
Passed 2 checks for SantaClaus
REINDEER
ELVES
```

## Concurrency and Thread Safety

Selection removes exactly one batch under the monitor. A separate lock serializes service while new arrivals can queue. Each ticket represents a distinct participant.

<details>
<summary>Review the implementation of SantaClaus.select</summary>

```java
private synchronized Group select(List<CompletableFuture<Group>> batch) throws InterruptedException {
    while (deer.size() < 9 && elves.size() < 3) wait();
    boolean deliver = deer.size() >= 9;
    var line = deliver ? deer : elves;
    for (int i = 0; i < (deliver ? 9 : 3); i++) batch.add(line.removeFirst());
    return deliver ? Group.REINDEER : Group.ELVES;
}
```

</details>

## Extensions

Cap consecutive deliveries to bound starvation if strict priority can be relaxed. Cancelling a returned ticket only stops observation of that visit.

## Test Coverage

- [x] `priorityAndBatches()` — When both queues are ready, nine reindeer finish before the first three elves. The next three remain queued.
- [x] `simultaneousArrivals()` — All nine tickets resolve to a single delivery with one concurrent Santa worker.
