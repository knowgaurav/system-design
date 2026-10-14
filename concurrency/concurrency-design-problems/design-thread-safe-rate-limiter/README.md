# Design Thread-Safe Rate Limiter

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** Token bucket · Per-client lock

Give each client a burst allowance and refill it at a constant rate. A request takes all requested tokens or none.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  A burst of two drains the bucket. At two tokens per second, a quarter second buys half a token. Another quarter makes one full request possible.

**Trace the demo** · [RateLimiterDemo](./src/main/java/com/systemdesign/concurrency/ratelimiter/RateLimiterDemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Where does a successful request take effect?** | The deduction occurs under the bucket monitor after refreshing the balance. |
| **Why retain fractions?** | Discarding partial credit while advancing the timestamp can indefinitely deny frequent callers. Floating point is approximate at the threshold. |

## Design Overview

```mermaid
flowchart TD
    N0["Find client"] --> N1["Lock bucket"] --> N2["Refill to cap"] --> N3["Test and deduct"]
    N2 -->|Insufficient credit| R["Reject request"]
```

## Complexity Analysis

Expected O(1) work per request and O(c) storage for c distinct clients.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.ratelimiter`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [RateLimiter.java](./src/main/java/com/systemdesign/concurrency/ratelimiter/RateLimiter.java) | Associate each client with one token bucket |
| main | [RateLimiterDemo.java](./src/main/java/com/systemdesign/concurrency/ratelimiter/RateLimiterDemo.java) | Run the Design Thread-Safe Rate Limiter example |
| main | [TokenBucket.java](./src/main/java/com/systemdesign/concurrency/ratelimiter/TokenBucket.java) | Serialize fractional refill and spending for one client |
| test | [RateLimiterTest.java](./src/test/java/com/systemdesign/concurrency/ratelimiter/RateLimiterTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.ratelimiter.RateLimiterTest
java -cp "$classes" com.systemdesign.concurrency.ratelimiter.RateLimiterDemo
```

### Verified Output

```text
Passed 2 checks for RateLimiter
true
false
true
```

## Concurrency and Thread Safety

Atomic creation prevents split quotas. The bucket samples monotonic nanoseconds, refills, checks and deducts within one monitor.

<details>
<summary>Review the implementation of TokenBucket.take</summary>

```java
synchronized boolean take(int amount) {
    if (available() < amount) return false;
    tokens -= amount;
    return true;
}
```

</details>

## Extensions

Idle entries are retained. To reclaim them safely, run acquisition and removal inside per-key compute and retire only fully replenished buckets.

## Test Coverage

- [x] `oneBurst()` — A client gets exactly ten successes among eighty contenders. A second client keeps its entire quota.
- [x] `fractionalRefill()` — Two partial intervals combine into one token and a long idle period fills only to capacity.
