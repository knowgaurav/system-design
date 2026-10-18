# Design Task Scheduler with Dependencies

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** Dependency graph · CompletableFuture

Register each task after its prerequisites. Independent roots may run together and a failed parent prevents dependent actions from starting.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  Two roots add 2 and 3 independently. The sum task depends on both, so it must observe 5 regardless of the order of root completion.

**Trace the demo** · [TaskSchedulerDemo](./src/main/java/com/systemdesign/concurrency/taskscheduler/TaskSchedulerDemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why avoid calling get inside pool workers?** | Workers waiting for queued parents can exhaust a fixed pool. Completion stages make pending children consume no worker. |
| **How do you rule out cycles?** | All edges point to earlier registrations. Accepting forward references would require explicit cycle validation before scheduling. |

## Design Overview

```mermaid
flowchart TD
    N0["Validate earlier IDs"] --> N1["Join parents"] --> N2["Dispatch on success"] --> N3["Publish completion"]
    N1 -->|Parent failed| R["Skip child action"] --> N3
```

## Complexity Analysis

O(d) registration for d dependencies and O(v + e) total graph storage for v tasks and e edges.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.taskscheduler`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [TaskScheduler.java](./src/main/java/com/systemdesign/concurrency/taskscheduler/TaskScheduler.java) | Validate dependencies and dispatch actions after successful joins |
| main | [TaskSchedulerDemo.java](./src/main/java/com/systemdesign/concurrency/taskscheduler/TaskSchedulerDemo.java) | Run the Design Task Scheduler with Dependencies example |
| test | [TaskSchedulerTest.java](./src/test/java/com/systemdesign/concurrency/taskscheduler/TaskSchedulerTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.taskscheduler.TaskSchedulerTest
java -cp "$classes" com.systemdesign.concurrency.taskscheduler.TaskSchedulerDemo
```

### Verified Output

```text
Passed 2 checks for TaskScheduler
Sum = 5
```

## Concurrency and Thread Safety

Registration serializes ID checks. The allOf stage completes once and schedules the child only on success. Workers never wait on queued prerequisites.

<details>
<summary>Review the implementation of TaskScheduler.submit</summary>

```java
public synchronized CompletionStage<Void> submit(String id, List<String> dependencies, Runnable action) {
    if (closed) throw new RejectedExecutionException();
    if (tasks.containsKey(id)) throw new IllegalArgumentException("duplicate task");
    var parents = dependencies.stream().map(this::lookup).toArray(CompletableFuture<?>[]::new);
    var task = CompletableFuture.allOf(parents).thenRunAsync(action, pool);
    tasks.put(id, task);
    return task.minimalCompletionStage();
}
```

</details>

## Extensions

Completion snapshots the current batch. Owner-side close first seals admission and drains accepted tasks before stopping the pool. Keep close outside task bodies.

## Test Coverage

- [x] `joinOnce()` — Two parent actions rendezvous before exactly one dependent action runs.
- [x] `transitiveFailure()` — Two descendants skip their actions while a separate root still succeeds.
