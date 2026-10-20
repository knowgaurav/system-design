# Traffic Light Controlled Intersection

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** Fair lock · Callback ordering

Road 1 starts green. Change lights only when needed, then let exactly one car cross. Road number alone determines eligibility.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  Cars from roads 1, 2, 2 and 1 cross in the demo. The third car uses the existing green light.

**Trace the demo** · [TrafficLightDemo](./src/main/java/com/systemdesign/concurrency/trafficlight/TrafficLightDemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Can a failed switch make the next car skip its callback?** | The tracked green changes only after the switch returns normally, so the next request retries. |
| **Why hold the lock through callbacks?** | Releasing early could switch the light while the current car still occupies the intersection. Callbacks must avoid reentry. |

## Design Overview

```mermaid
flowchart TD
    N0["Acquire intersection"] --> N1["Switch if necessary"] --> N2["Cross"] --> N3["Release even on failure"]
    N1 -->|Callback throws| N3
```

## Complexity Analysis

O(1) controller state and work per car, excluding queued threads and callback duration.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.trafficlight`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [TrafficLight.java](./src/main/java/com/systemdesign/concurrency/trafficlight/TrafficLight.java) | Serialize light changes and car crossings |
| main | [TrafficLightDemo.java](./src/main/java/com/systemdesign/concurrency/trafficlight/TrafficLightDemo.java) | Run the Traffic Light Controlled Intersection example |
| test | [TrafficLightTest.java](./src/test/java/com/systemdesign/concurrency/trafficlight/TrafficLightTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.trafficlight.TrafficLightTest
java -cp "$classes" com.systemdesign.concurrency.trafficlight.TrafficLightDemo
```

### Verified Output

```text
Passed 2 checks for TrafficLight
Cross 1
Green 2
Cross 2
Cross 2
Green 1
Cross 1
```

## Concurrency and Thread Safety

A single lock encloses switching and crossing. Record the new green only after a successful switch. A failed crossing leaves that switch in effect.

<details>
<summary>Review the implementation of TrafficLight.carArrived</summary>

```java
public void carArrived(int road, Runnable turnGreen, Runnable cross) throws InterruptedException {
    if (road != 1 && road != 2) throw new IllegalArgumentException();
    intersection.lockInterruptibly();
    try {
        if (road != green) {
            turnGreen.run();
            green = road;
        }
        cross.run();
    } finally {
        intersection.unlock();
    }
}
```

</details>

## Extensions

To batch one road, count active crossings and change color only when that count reaches zero. Bound each batch to protect the other queue.

## Test Coverage

- [x] `oneCarAtATime()` — Sixty arrivals never cross simultaneously and each observes its own green light.
- [x] `failedSwitch()` — A failed switch frees the controller and a later car retries the change.
