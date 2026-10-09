# Sleeping Barber

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** Bounded waiting room · Futures

A customer takes an available chair or leaves. Each accepted customer gets a completion ticket for their own haircut.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  With one barber occupied and one chair filled, customer three leaves. Releasing the first haircut lets the second begin.

**Trace the demo** · [BarberShopDemo](./src/main/java/com/systemdesign/concurrency/barbershop/BarberShopDemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **What happens with no customers?** | Pool workers park on an empty queue. There is no polling loop and no separate wakeup flag. |
| **Why give each customer a future?** | A shared completion semaphore can let the wrong customer leave after a haircut. |

## Design Overview

```mermaid
flowchart TD
    N0["Arrive"] --> N1["Claim worker or waiting chair"] --> N2["Cut hair"] --> N3["Complete personal ticket"]
    N0 -->|All chairs full| R["Leave without service"]
```

## Complexity Analysis

O(1) queue operations and O(chairs + workers) resident jobs.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.barbershop`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [BarberShop.java](./src/main/java/com/systemdesign/concurrency/barbershop/BarberShop.java) | Admit customers and manage the barber workers |
| main | [BarberShopDemo.java](./src/main/java/com/systemdesign/concurrency/barbershop/BarberShopDemo.java) | Run the Sleeping Barber example |
| test | [BarberShopTest.java](./src/test/java/com/systemdesign/concurrency/barbershop/BarberShopTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.barbershop.BarberShopTest
java -cp "$classes" com.systemdesign.concurrency.barbershop.BarberShopDemo
```

### Verified Output

```text
Passed 2 checks for BarberShop
Haircuts = 6
```

## Concurrency and Thread Safety

A bounded executor couples admission with queue insertion. Idle barbers block on the queue. Closing from the owner drains accepted visits.

<details>
<summary>Review the implementation of BarberShop.visit</summary>

```java
public Optional<Future<?>> visit(Runnable haircut) {
    try {
        return Optional.of(barbers.submit(haircut));
    } catch (RejectedExecutionException fullOrClosed) {
        return Optional.empty();
    }
}
```

</details>

## Extensions

Set workers above one to open more barber stations. FIFO queue order then allows out-of-order completion.

## Test Coverage

- [x] `fullWaitingRoom()` — Keep one haircut active and one customer queued. The next arrival leaves and accepted visits finish in order.
- [x] `multipleBarbers()` — Two barbers finish all forty accepted requests, each with its own completion ticket.
