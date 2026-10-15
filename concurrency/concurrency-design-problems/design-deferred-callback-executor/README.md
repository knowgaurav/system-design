# Design Deferred Callback Executor

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** Deadline queue · Atomic claim

Schedule a callback after a nonnegative delay. A pending ticket can be cancelled. The owner closes the timer and discards pending delayed jobs.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  Schedule a distant deadline and then an immediate callback. The timer revises its wait and runs the new head. Cancel the distant ticket.

**Trace the demo** · [DeferredCallbackExecutorDemo](./src/main/java/com/systemdesign/concurrency/deferredcallbackexecutor/DeferredCallbackExecutorDemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **What prevents a lost wakeup?** | Inserting an earlier deadline causes the scheduled executor to reconsider its delayed queue head. |
| **Why use one worker?** | It preserves start order among ready deadlines. One slow callback can delay all later work. Awaiting its own successor would deadlock. |

## Design Overview

```mermaid
flowchart TD
    N0["Register deadline"] --> N1["Wait for earliest"] --> N2["Claim ticket"] --> N3["Execute callback"] --> N4["Complete future"]
    N0 --> C["Cancel pending ticket"] -->|Claim wins| R["Remove from timer"]
```

## Complexity Analysis

O(log n) insertion or removal and O(n) queued tickets.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.deferredcallbackexecutor`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [DeferredCallbackExecutor.java](./src/main/java/com/systemdesign/concurrency/deferredcallbackexecutor/DeferredCallbackExecutor.java) | Schedule work and resolve cancellation against execution |
| main | [DeferredCallbackExecutorDemo.java](./src/main/java/com/systemdesign/concurrency/deferredcallbackexecutor/DeferredCallbackExecutorDemo.java) | Run the Design Deferred Callback Executor example |
| test | [DeferredCallbackExecutorTest.java](./src/test/java/com/systemdesign/concurrency/deferredcallbackexecutor/DeferredCallbackExecutorTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.deferredcallbackexecutor.DeferredCallbackExecutorTest
java -cp "$classes" com.systemdesign.concurrency.deferredcallbackexecutor.DeferredCallbackExecutorDemo
```

### Verified Output

```text
Passed 3 checks for DeferredCallbackExecutor
first
Cancelled pending = true
```

## Concurrency and Thread Safety

The JDK timer owns heap ordering and wakeups. One CAS decides whether cancellation or execution claims a ticket. A running callback retains the claim even if it throws.

<details>
<summary>Review the implementation of DeferredCallbackExecutor.schedule</summary>

```java
public Ticket schedule(Runnable action, long delayMs) {
    if (delayMs < 0) throw new IllegalArgumentException();
    var ticket = new Ticket();
    Objects.requireNonNull(action);
    ticket.future = timer.schedule(() -> {
        if (ticket.claimed.compareAndSet(false, true)) action.run();
    }, delayMs, TimeUnit.MILLISECONDS);
    return ticket;
}
```

</details>

## Extensions

Dispatch claimed callbacks to a separate pool for throughput if execution order may vary. Propagate callback failures through the ticket future.

## Test Coverage

- [x] `earlierDeadlineAndCancellation()` — A new earlier deadline runs no sooner than requested. A pending later task cancels only once.
- [x] `concurrentRegistration()` — Fifty simultaneous registrations each produce one completed action.
- [x] `runningCannotCancel()` — After the callback signals entry, a cancellation attempt fails before it can finish.
