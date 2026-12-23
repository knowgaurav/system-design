# <Topic Title>

> **Track:** Concurrency · **Category:** `<category>` · **Key Concepts:** `<e.g., Condition Variables, Lock Ordering, Backpressure>`

One-to-two sentence summary of the concurrency challenge, invariant, and synchronization solution demonstrated here.

---

## Concurrency Model & Invariants

```mermaid
sequenceDiagram
    participant Producer
    participant Buffer as Shared State (Guarded)
    participant Consumer
    Producer->>Buffer: acquire & mutate
    Buffer-->>Consumer: signal condition
```

- **Shared mutable state:** 
- **Safety invariants:** (what must never happen: lost updates, torn reads, invariant violations)
- **Liveness guarantees:** (deadlock-free, bounded waiting / starvation handling)

---

## Synchronization Trade-offs

| Decision | Choice Made | Why / Alternative Considered |
|---|---|---|
| Primitive | | |
| Contention / Granularity | | |
| Deadlock / Starvation Risk | | |

---

## Quickstart & Stress Verification

```bash
make run
make test
```

### Stress / Race-Detector Results

```text
# Paste race-detector output, broken-vs-fixed comparison, or contention benchmark results here.
```

---

## References

- 
