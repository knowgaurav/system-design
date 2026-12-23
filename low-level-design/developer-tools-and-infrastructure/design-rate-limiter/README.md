# Design Rate Limiter

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Sliding window, monotonic clock

Limit each key to a fixed number of accepted requests in a rolling time window.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class RateLimiterDemo {
        +main()
    }
    class RateLimiterService {
        +allow()
        +prune()
        +tier()
        +assign()
    }
    class TokenBucketStrategy {
        +allow()
    }
    class RateLimitingStrategy
    class SlidingWindow {
        +allow()
    }
    class FixedWindowStrategy {
        +allow()
    }
    RateLimiterDemo ..> RateLimiterService
    RateLimiterDemo ..> TokenBucketStrategy
    RateLimiterService ..> RateLimitingStrategy
    TokenBucketStrategy ..|> RateLimitingStrategy
    SlidingWindow ..|> RateLimitingStrategy
    FixedWindowStrategy ..|> RateLimitingStrategy
```

### Rules and scope

The window excludes requests exactly one window old. Denials consume no quota. Pass System::nanoTime for a live clock or a controlled ticker for tests.

## Complexity and Trade-offs

Each accepted timestamp enters and leaves its deque once, giving amortized O(1) checks. Storage is bounded per key. Call prune to remove idle keys.

## Extensions

Fixed windows, token buckets, sliding logs, user overrides, tiers and live quota changes.

Sliding logs keep one timestamp per accepted request. Fixed windows and token buckets keep constant state per key but have different burst behavior.

## Concurrency and Thread Safety

Strategy selection and reconfiguration use the service lock. Each strategy updates a key atomically. Reconfiguring one user starts a new quota for that user only.

## Test Coverage

- **Behavior**  [`windowBoundary`](./src/test/java/com/systemdesign/lld/ratelimiter/RateLimiterTest.java), [`concurrentQuota`](./src/test/java/com/systemdesign/lld/ratelimiter/RateLimiterTest.java), [`denialsDoNotExtendWindow`](./src/test/java/com/systemdesign/lld/ratelimiter/RateLimiterTest.java), [`refill`](./src/test/java/com/systemdesign/lld/ratelimiter/RateLimiterTest.java), [`liveChange`](./src/test/java/com/systemdesign/lld/ratelimiter/RateLimiterTest.java)
- **Concurrency**  [`refillRace`](./src/main/java/com/systemdesign/lld/ratelimiter/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`RateLimiterDemo.java`](./src/main/java/com/systemdesign/lld/ratelimiter/RateLimiterDemo.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/ratelimiter/concurrency/ConcurrencyDemo.java)

**extensions**

- [`SlidingWindow.java`](./src/main/java/com/systemdesign/lld/ratelimiter/extensions/SlidingWindow.java)

**service**

- [`RateLimiterService.java`](./src/main/java/com/systemdesign/lld/ratelimiter/service/RateLimiterService.java)

**strategies**

- [`FixedWindowStrategy.java`](./src/main/java/com/systemdesign/lld/ratelimiter/strategies/FixedWindowStrategy.java)
- [`RateLimitingStrategy.java`](./src/main/java/com/systemdesign/lld/ratelimiter/strategies/RateLimitingStrategy.java)
- [`TokenBucketStrategy.java`](./src/main/java/com/systemdesign/lld/ratelimiter/strategies/TokenBucketStrategy.java)

**tests**

- [`RateLimiterTest.java`](./src/test/java/com/systemdesign/lld/ratelimiter/RateLimiterTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.ratelimiter.RateLimiterTest
java -cp out com.systemdesign.lld.ratelimiter.RateLimiterDemo
java -cp out com.systemdesign.lld.ratelimiter.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] windowBoundary
  [PASS] concurrentQuota
  [PASS] denialsDoNotExtendWindow
  [PASS] refill
  [PASS] liveChange
  [PASS] refillRace
Results: 6 passed, 0 failed
First call = true
Burst = false
Verified refillRace
```
