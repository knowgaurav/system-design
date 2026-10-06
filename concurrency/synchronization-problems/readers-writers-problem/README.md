# Readers-Writers Problem

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** Read-write lock · Fair admission

Protect a mutable record while allowing several readers to inspect it concurrently.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  Twenty writers increment an ordinary array cell. A subsequent reader sees 20. The test also makes two readers meet inside the critical section.

**Trace the demo** · [ReadersWritersDemo](./src/main/java/com/systemdesign/concurrency/readerswriters/ReadersWritersDemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Can two writers ever overlap?** | Both require exclusive access to the same lock, including when they update different fields. |
| **Why use fair admission?** | New readers normally queue behind an older writer. Unrestricted reader preference can keep postponing a pending write. |

## Design Overview

```mermaid
flowchart TD
    N0["Request access"] --> N1["Admit readers together or one writer"] --> N2["Run action"] --> N3["Unlock"]
    N0 -->|Conflicting access| W["Queue in fair order"] --> N1
```

## Complexity Analysis

O(1) acquisition on an uncontended path with O(w) queued requests.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.readerswriters`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [ReadersWriters.java](./src/main/java/com/systemdesign/concurrency/readerswriters/ReadersWriters.java) | Allow overlapping reads and protect exclusive writes |
| main | [ReadersWritersDemo.java](./src/main/java/com/systemdesign/concurrency/readerswriters/ReadersWritersDemo.java) | Run the Readers-Writers Problem example |
| test | [ReadersWritersTest.java](./src/test/java/com/systemdesign/concurrency/readerswriters/ReadersWritersTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.readerswriters.ReadersWritersTest
java -cp "$classes" com.systemdesign.concurrency.readerswriters.ReadersWritersDemo
```

### Verified Output

```text
Passed 2 checks for ReadersWriters
Published total = 20
```

## Concurrency and Thread Safety

Every access must use the same gate. A write excludes readers and writers. Unlocking in finally preserves progress after failures.

<details>
<summary>Review the implementation of ReadersWriters.runLocked</summary>

```java
private void runLocked(Lock lock, Runnable action) throws InterruptedException {
    lock.lockInterruptibly();
    try {
        action.run();
    } finally {
        lock.unlock();
    }
}
```

</details>

## Extensions

For a read followed by a possible update, release the read lock, acquire write access and recheck. Upgrading in place can deadlock.

## Test Coverage

- [x] `parallelReaders()` — Two read actions meet at a latch while each still owns shared access.
- [x] `exclusiveUpdates()` — A reader never observes one half of a paired write. The final values both equal 100.
