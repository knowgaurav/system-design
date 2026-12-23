# Design Rate Limiter

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Fixed window`, `Token bucket`, `Sliding log`, `Per-user quotas`

`RateLimiterService` applies a `RateLimitingStrategy`. `FixedWindowStrategy` stores a count and window start for each user. `TokenBucketStrategy` keeps available tokens and a last-refill time.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-rate-limiter#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  A quota permits five requests per minute. Five requests just before a fixed boundary and five just after can pass in a short burst. A sliding log still sees the earlier five.

**Trace the demo** · [RateLimiterDemo](./src/main/java/com/systemdesign/lld/ratelimiter/RateLimiterDemo.java)

The fixed window admits five consecutive requests for one user and rejects the sixth. Compare a window reset with a token bucket that replenishes over time.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **What do bucket size and refill rate control?** | Capacity limits the immediate burst. The refill rate controls sustained traffic. Cap accumulated tokens at capacity after a long idle period. |
| **Why must refill and consumption be atomic?** | Two callers can both see the last token and both succeed. Refill, test and consume under the same per-user boundary. |
| **What does a sliding window cost?** | Keep accepted timestamps, evict expired entries and count the remainder. It gives a rolling limit at the cost of memory proportional to accepted requests in the window. |
| **What changes when a user receives a custom limit?** | Choose the user override before the tier policy and define what happens to existing usage. A reset can admit an immediate burst. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class RateLimitingStrategy {
        <<interface>>
        +allowRequest(String userId) boolean
    }

    class FixedWindowStrategy {
        -int maxRequests
        -long windowSizeInMillis
        -Map~String, UserRequestInfo~ userRequestMap
        +FixedWindowStrategy(int maxRequests, long windowSizeInSeconds)
        +allowRequest(String userId) boolean
    }

    class UserRequestInfo {
        ~long windowStart
        ~int requestCount
        +reset(long newStart) void
    }

    class TokenBucketStrategy {
        -int capacity
        -int refillRatePerSecond
        -Map~String, TokenBucket~ userBuckets
        +TokenBucketStrategy(int capacity, int refillRatePerSecond)
        +allowRequest(String userId) boolean
    }

    class TokenBucket {
        ~int tokens
        ~int capacity
        ~int refillRatePerSecond
        ~long lastRefillTimestamp
        +refill(long currentTime) void
    }

    class RateLimiterService {
        -RateLimiterService instance
        -RateLimitingStrategy rateLimitingStrategy
        -RateLimiterService()
        +getInstance() RateLimiterService
        +setRateLimitingStrategy(RateLimitingStrategy strategy) void
        +handleRequest(String userId) void
    }

    RateLimitingStrategy <|.. FixedWindowStrategy
    RateLimitingStrategy <|.. TokenBucketStrategy
    FixedWindowStrategy *-- UserRequestInfo
    TokenBucketStrategy *-- TokenBucket
    RateLimiterService o--> RateLimitingStrategy
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Check a fixed window | $O(1)$ | $O(1)$ | One user lookup and counter update. |
| Consume a token | $O(1)$ | $O(1)$ | Calculate elapsed refill time without adding tokens one by one. |
| Check a sliding log | $O(1)$ | $O(K)$ | Amortized time. Each of K retained timestamps enters and leaves once. |

---

## Project Layout

```text
design-rate-limiter/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/ratelimiter/
    │   ├── service/
    │   │   └── RateLimiterService.java    # handleRequest()
    │   ├── strategies/
    │   │   ├── FixedWindowStrategy.java   # RateLimitingStrategy · allowRequest()
    │   │   ├── RateLimitingStrategy.java  # allowRequest()
    │   │   └── TokenBucketStrategy.java   # RateLimitingStrategy · allowRequest()
    │   └── RateLimiterDemo.java           # Run the course scenarios
    └── test/java/com/systemdesign/lld/ratelimiter/
        └── RateLimiterTest.java           # Concurrent quota and client isolation
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `service` | [RateLimiterService.java](./src/main/java/com/systemdesign/lld/ratelimiter/service/RateLimiterService.java) |
| `strategies` | [FixedWindowStrategy.java](./src/main/java/com/systemdesign/lld/ratelimiter/strategies/FixedWindowStrategy.java) · [RateLimitingStrategy.java](./src/main/java/com/systemdesign/lld/ratelimiter/strategies/RateLimitingStrategy.java) · [TokenBucketStrategy.java](./src/main/java/com/systemdesign/lld/ratelimiter/strategies/TokenBucketStrategy.java) |
| Main | [RateLimiterDemo.java](./src/main/java/com/systemdesign/lld/ratelimiter/RateLimiterDemo.java) |
| Local test | [RateLimiterTest.java](./src/test/java/com/systemdesign/lld/ratelimiter/RateLimiterTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-rate-limiter#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-rate-limiter#5-run-and-test)

From this folder, run the local check for **concurrent quota and client isolation** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.ratelimiter.RateLimiterTest
java -cp "$classes" com.systemdesign.lld.ratelimiter.RateLimiterDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Concurrent quota and client isolation

=== Fixed Window Demo ===
Request from user user123 is allowed
Request from user user123 is allowed
Request from user user123 is allowed
Request from user user123 is allowed
Request from user user123 is allowed
Request from user user123 is rejected: Rate limit exceeded
Request from user user123 is rejected: Rate limit exceeded
Request from user user123 is rejected: Rate limit exceeded
Request from user user123 is rejected: Rate limit exceeded
Request from user user123 is rejected: Rate limit exceeded

=== Token Bucket Demo ===
Request from user user123 is allowed
Request from user user123 is allowed
Request from user user123 is allowed
Request from user user123 is allowed
Request from user user123 is allowed
Request from user user123 is rejected: Rate limit exceeded
Request from user user123 is rejected: Rate limit exceeded
Request from user user123 is rejected: Rate limit exceeded
Request from user user123 is rejected: Rate limit exceeded
Request from user user123 is rejected: Rate limit exceeded
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-rate-limiter#6-concurrency-and-thread-safety)

Fixed windows synchronize on the client’s request record. Token buckets synchronize on the bucket. Refill and consumption must be one decision for that client.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
public boolean allowRequest(String userId) {
    long currentTime = System.currentTimeMillis();
    userRequestMap.putIfAbsent(userId, new UserRequestInfo(currentTime));
    UserRequestInfo requestInfo = userRequestMap.get(userId);

    synchronized (requestInfo) {
        if (currentTime - requestInfo.windowStart >= windowSizeInMillis) {
            requestInfo.reset(currentTime);
        }
        if (requestInfo.requestCount < maxRequests) {
            requestInfo.requestCount++;
            return true;
        }
        return false;
    }
}
```

```java
public boolean allowRequest(String userId) {
    long currentTime = System.currentTimeMillis();
    userBuckets.putIfAbsent(userId, new TokenBucket(capacity, refillRatePerSecond, currentTime));
    TokenBucket bucket = userBuckets.get(userId);

    synchronized (bucket) {
        bucket.refill(currentTime);
        if (bucket.tokens > 0) {
            bucket.tokens--;
            return true;
        }
        return false;
    }
}
```

```java
userRequestMap.putIfAbsent(userId, new UserRequestInfo(currentTime));
UserRequestInfo requestInfo = userRequestMap.get(userId);
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-rate-limiter#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Sliding Window Log Algorithm</summary>

```java
class SlidingWindowLogStrategy implements RateLimitingStrategy {
    private final int maxRequests;
    private final long windowSizeInMillis;
    private final Map<String, Deque<Long>> userLogs = new ConcurrentHashMap<>();

    public boolean allowRequest(String userId) {
        long now = System.currentTimeMillis();
        Deque<Long> log = userLogs.computeIfAbsent(userId, k -> new ArrayDeque<>());
        synchronized (log) {
            while (!log.isEmpty() && log.peekFirst() <= now - windowSizeInMillis) {
                log.pollFirst();
            }
            if (log.size() < maxRequests) {
                log.addLast(now);
                return true;
            }
            return false;
        }
    }
}
```

</details>

<details>
<summary>Per-User and Per-Tier Limits</summary>

```java
class RateLimitRule {
    final int maxRequests;
    final long windowSizeInMillis;
    RateLimitRule(int maxRequests, long windowSizeInMillis) {
        this.maxRequests = maxRequests;
        this.windowSizeInMillis = windowSizeInMillis;
    }
}

RateLimitRule rule = ruleProvider.ruleFor(userId);
if (requestInfo.requestCount < rule.maxRequests) {
    requestInfo.requestCount++;
    return true;
}
```

</details>

<details>
<summary>Dynamic Limit Reconfiguration</summary>

```java
class FixedWindowStrategy implements RateLimitingStrategy {

    private final AtomicInteger maxRequests;

    public void updateLimit(int newLimit) {
        maxRequests.set(newLimit);
    }

    public boolean allowRequest(String userId) {

        return requestInfo.requestCount < maxRequests.get();
    }
}
```

</details>
