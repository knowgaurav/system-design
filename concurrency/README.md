# Concurrency & Multithreading (Java)

## Interview questions

**31 standalone Java 25 projects** in four groups. Each project includes an original implementation, an executable demo, a test suite and interview revision notes. The packages follow the low-level design projects, with one topic under `com.systemdesign.concurrency` and matching main and test roots.

Use the **Quickstart** in any topic. The commands require only JDK 25. The links open the local projects.

### Suggested revision path

1. Trace the permit handoff in **Print Foo Bar Alternately**. Compare the semaphore buffer with the two-condition blocking queue.
2. Identify the operation that decides a race in the **TTL cache**, **ticket booking system** and **lock-free queue**.
3. Compare waiting for all parents in the **task scheduler** with waiting for a complete level in **concurrent BFS**. Explain why DFS can relax that order.

## Synchronization Problems

| Topic | Key concepts |
|---|---|
| [Print Foo Bar Alternately](./synchronization-problems/print-foobar-alternately/) | Semaphore handoff · Ordering |
| [Print Zero Even Odd](./synchronization-problems/print-zero-even-odd/) | Semaphores · Parity dispatch |
| [Fizz Buzz Multithreaded](./synchronization-problems/fizz-buzz-multithreaded/) | Monitor · Predicate dispatch |
| [Building H2O Molecule](./synchronization-problems/building-h2o/) | Monitor · Group admission |
| [Readers-Writers Problem](./synchronization-problems/readers-writers-problem/) | Read-write lock · Fair admission |
| [Unisex Bathroom](./synchronization-problems/unisex-bathroom/) | Fair turnstile · Capacity |
| [Bounded Buffer](./synchronization-problems/bounded-buffer/) | Counting semaphores · FIFO |
| [Sleeping Barber](./synchronization-problems/sleeping-barber/) | Bounded waiting room · Futures |
| [Dining Philosophers](./synchronization-problems/dining-philosophers/) | Lock ordering · Deadlock prevention |
| [Cigarette Smokers Problem](./synchronization-problems/cigarette-smokers/) | Guarded monitor · Atomic pair |
| [Santa Claus Problem](./synchronization-problems/santa-claus-problem/) | Batch selection · Priority |
| [Print in Order](./synchronization-problems/print-in-order/) | CountDownLatch · Publication |

## Concurrency Design Problems

| Topic | Key concepts |
|---|---|
| [Design Thread-Safe Cache with TTL](./concurrency-design-problems/design-thread-safe-cache-with-ttl/) | Per-key compute · Lazy expiry |
| [Design Thread-Safe Rate Limiter](./concurrency-design-problems/design-thread-safe-rate-limiter/) | Token bucket · Per-client lock |
| [Design Deferred Callback Executor](./concurrency-design-problems/design-deferred-callback-executor/) | Deadline queue · Atomic claim |
| [Design Ticket Booking System](./concurrency-design-problems/design-ticket-booking-system/) | Two-phase booking · Atomic groups |
| [Design Multithreaded Web Crawler](./concurrency-design-problems/design-multithreaded-web-crawler/) | Completion service · Host quotas |
| [Design Multithreaded Pub-Sub System](./concurrency-design-problems/design-multithreaded-pub-sub-system/) | Asynchronous fan-out · Backpressure |
| [Design Task Scheduler with Dependencies](./concurrency-design-problems/design-task-scheduler-with-dependencies/) | Dependency graph · CompletableFuture |
| [Design Thread-Safe Connection Pool](./concurrency-design-problems/design-thread-safe-connection-pool/) | Timed wait · Lease ownership |
| [Traffic Light Controlled Intersection](./concurrency-design-problems/traffic-light-controlled-intersection/) | Fair lock · Callback ordering |

## Concurrent Data Structures

| Topic | Key concepts |
|---|---|
| [Design Concurrent HashMap](./concurrent-data-structures/design-concurrent-hashmap/) | Lock striping · Atomic initialization |
| [Design Thread-Safe Blocking Queue](./concurrent-data-structures/design-thread-safe-blocking-queue/) | Two conditions · Interruptible FIFO |
| [Design Concurrent Bloom Filter](./concurrent-data-structures/design-concurrent-bloom-filter/) | Atomic bit sets · Exclusive reset |
| [Design Lock-Free Queue](./concurrent-data-structures/design-lock-free-queue/) | Michael–Scott queue · CAS helping |
| [Design Concurrent Priority Queue](./concurrent-data-structures/design-concurrent-priority-queue/) | Heap · Linearizable extraction |
| [Design Thread-Safe Trie](./concurrent-data-structures/design-thread-safe-trie/) | Read-write lock · Prefix pruning |

## Multi-threaded Algorithms

| Topic | Key concepts |
|---|---|
| [Multi-threaded Merge Sort](./multi-threaded-algorithms/multi-threaded-merge-sort/) | Fork/join · Disjoint ranges |
| [Multi-threaded Word Frequency Counter](./multi-threaded-algorithms/multi-threaded-word-frequency-counter/) | MapReduce · Token boundaries |
| [Concurrent BFS/DFS Graph Traversal](./multi-threaded-algorithms/concurrent-bfs-dfs-graph-traversal/) | Level barriers · Work stealing |
| [Design Parallel Array Mapper](./multi-threaded-algorithms/design-parallel-array-mapper/) | Bounded workers · Failure propagation |
