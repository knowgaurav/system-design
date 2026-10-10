# Cigarette Smokers Problem

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** Guarded monitor · Atomic pair

An agent supplies two different ingredients. Only the worker owning the missing ingredient may consume the pair.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  For matches and tobacco the paper owner proceeds. The table must clear before the agent places another pair.

**Trace the demo** · [SmokersDemo](./src/main/java/com/systemdesign/concurrency/smokers/SmokersDemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **How is an eligible worker identified?** | Its permanent ingredient must be absent from the complete two-item table. |
| **Why avoid acquiring ingredients independently?** | Two workers could each take one and both wait forever for the other. |

## Design Overview

```mermaid
flowchart TD
    N0["Place distinct pair"] --> N1["Wake owners"] --> N2["Match missing ingredient"] --> N3["Clear both"]
    N3 -->|Agent resumes| N0
```

## Complexity Analysis

O(1) time per round for three roles and O(1) table space.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.smokers`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [Smokers.java](./src/main/java/com/systemdesign/concurrency/smokers/Smokers.java) | Offer a pair and select its matching owner |
| main | [SmokersDemo.java](./src/main/java/com/systemdesign/concurrency/smokers/SmokersDemo.java) | Run the Cigarette Smokers Problem example |
| test | [SmokersTest.java](./src/test/java/com/systemdesign/concurrency/smokers/SmokersTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.smokers.SmokersTest
java -cp "$classes" com.systemdesign.concurrency.smokers.SmokersDemo
```

### Verified Output

```text
Passed 2 checks for Smokers
012
```

## Concurrency and Thread Safety

The eligibility test and pair removal use one monitor. Workers cannot split the two resources. The use callback must be short and nonblocking.

<details>
<summary>Review the implementation of Smokers.take</summary>

```java
public synchronized void take(Ingredient owned, Runnable use) throws InterruptedException {
    Objects.requireNonNull(owned);
    while (table.size() != 2 || table.contains(owned)) wait();
    try {
        use.run();
    } finally {
        table.clear();
        notifyAll();
    }
}
```

</details>

## Extensions

If the agent must signal ingredients independently, add helper threads to collect arrivals and signal the matching owner. This version allows an atomic pair deposit.

## Test Coverage

- [x] `matchingPairs()` — Each of 120 deposits goes to the unique owner of the missing ingredient.
- [x] `rejectDuplicates()` — A repeated ingredient fails validation before occupying the table.
