# <Topic Title>

> **Track:** Concurrency · **Stack:** Java 25 · **Key Concepts:** `<e.g., ReentrantLock, Condition, AtomicReference, Virtual Threads>`

One-to-two sentence summary of the concurrency challenge, invariant, and Java synchronization solution demonstrated here.

---

## Concurrency Model & Invariants

```mermaid
sequenceDiagram
    participant Producer
    participant Buffer as Shared State (Guarded)
    participant Consumer
    Producer->>Buffer: lock & mutate
    Buffer-->>Consumer: signal condition
```

- **Shared mutable state:** 
- **Safety invariants:** (what must never happen: lost updates, visibility bugs, broken invariants)
- **Liveness guarantees:** (deadlock-free, fairness / bounded waiting, cancellation handling)

---

## Synchronization Trade-offs

| Decision | Choice Made | Why / Alternative Considered |
|---|---|---|
| Primitive (`synchronized` / `ReentrantLock` / `Atomic*` / etc.) | | |
| Contention & Memory Visibility | | |
| Deadlock / Starvation Risk | | |

---

## Quickstart & Stress Verification

```bash
# Run stress tests / demo
./mvnw test
# or: javac -d out src/main/java/**/*.java && java -cp out Main
```

### Stress / Contention Results

```text
# Paste broken-vs-fixed comparison, stress-test pass counts, or throughput numbers here.
```

---

## References

- 
