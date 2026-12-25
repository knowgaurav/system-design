<a id="readme-top"></a>

<p align="center">
  <img src="./assets/banner.jpg" alt="System Design & Concurrency Banner" width="100%" />
</p>

# System Design & Concurrency (Java)

Hands-on **Java 25 LTS** implementations, architecture write-ups, and Excalidraw diagrams across **Low-Level Design**, **High-Level Design**, and **Concurrency**.

---

## Tracks

<p align="center">
  <img src="./assets/tracks-overview.jpg" alt="Low-Level Design, High-Level Design, and Concurrency Tracks" width="100%" />
</p>

| Track | Focus | Explore |
|---|---|---|
| **Low-Level Design (LLD)** | Object-oriented modeling, SOLID principles, design patterns, runnable Java 25 implementations, local test suites, revision notes, and class diagrams | [low-level-design/](./low-level-design/) |
| **High-Level Design (HLD)** | Distributed systems architecture notes (scope, estimates, API/data model, trade-offs, deep dives, failure modes) and architecture diagrams | [high-level-design/](./high-level-design/) |
| **Concurrency** | Synchronization primitives, concurrency design problems, concurrent and lock-free data structures, multi-threaded algorithms, runnable demos, and tests | [concurrency/](./concurrency/) |

---

## Important Topics for Revision

> High-yield interview problems to prioritize across all three tracks.

| Project | Track | Key Concepts | Artifacts |
|---|---|---|---|
| [Design LRU Cache](./low-level-design/data-structure-and-search/design-lru-cache/) | LLD | O(1) `HashMap` + Doubly Linked List, sentinel nodes, `synchronized` | Java 25 + Tests + Diagram |
| [Design Autocomplete System](./low-level-design/data-structure-and-search/design-autocomplete-system/) | LLD | Trie, DFS, Strategy, Builder | Java 25 + Tests + Diagram |
| [Design Online Stock Exchange](./low-level-design/financial-and-payment-systems/design-online-stock-exchange/) | LLD | Order book, price-time priority, Execution Strategy, Order State | Java 25 + Tests + Diagram |
| [Design Task Scheduler](./low-level-design/developer-tools-and-infrastructure/design-task-scheduler/) | LLD | Priority queue, Scheduling Strategy, worker coordination, retries | Java 25 + Tests + Diagram |
| [Google Docs](./high-level-design/real-time-communication/design-google-docs/notes-google-docs.md) | HLD | Real-time collaboration, Operational Transform, CRDT, WebSockets | Architecture Notes + [Diagram](./high-level-design/real-time-communication/design-google-docs/diagram-google-docs.excalidraw) |
| [Uber](./high-level-design/location-based-services/design-uber/notes-uber.md) | HLD | Geospatial indexing, dispatch matching, real-time location, locking | Architecture Notes + [Diagram](./high-level-design/location-based-services/design-uber/diagram-uber.excalidraw) |
| [Payment System](./high-level-design/bookings-and-payments/design-payment-system/notes-payment-system.md) | HLD | Idempotency, double-entry ledger, PSP integration, reconciliation | Architecture Notes + [Diagram](./high-level-design/bookings-and-payments/design-payment-system/diagram-payment-system.excalidraw) |
| [Stock Exchange](./high-level-design/bookings-and-payments/design-stock-exchange/notes-stock-exchange.md) | HLD | Low-latency matching engine, sequencer, event sourcing | Architecture Notes + [Diagram](./high-level-design/bookings-and-payments/design-stock-exchange/diagram-stock-exchange.excalidraw) |
| [Design Lock-Free Queue](./concurrency/concurrent-data-structures/design-lock-free-queue/) | Concurrency | Michael–Scott queue, CAS helping, lock-free progress | Java 25 + Tests + Diagram |
| [Design Concurrent HashMap](./concurrency/concurrent-data-structures/design-concurrent-hashmap/) | Concurrency | Lock striping, atomic initialization, contention scaling | Java 25 + Tests + Diagram |
| [Design Thread-Safe Cache with TTL](./concurrency/concurrency-design-problems/design-thread-safe-cache-with-ttl/) | Concurrency | Per-key compute, lazy expiry, race-free eviction | Java 25 + Tests + Diagram |
| [Design Task Scheduler with Dependencies](./concurrency/concurrency-design-problems/design-task-scheduler-with-dependencies/) | Concurrency | DAG dependency graph, `CompletableFuture`, topological execution | Java 25 + Tests + Diagram |

---

## Repository Structure

```text
system-design/
├── low-level-design/        # Standalone Java 25 LLD projects (src/, tests, README, .excalidraw)
├── high-level-design/       # System design write-ups (notes-*.md, diagram-*.excalidraw)
└── concurrency/             # Standalone Java 25 concurrency projects (src/, tests, README, .excalidraw)
```

---

## Quickstart

Every Java project under `low-level-design/` and `concurrency/` compiles and runs independently using **JDK 25** alone — no Maven or Gradle required. Check the **Quickstart** section inside any topic's `README.md`, or run:

```bash
cd <topic-directory>
classes="$(mktemp -d)"
javac -d "$classes" $(find src -name '*.java')
java -cp "$classes" <fully.qualified.DemoOrTestClass>
```

<p align="right">(<a href="#readme-top">back to top</a>)</p>

---

## Using with Obsidian

This repository is structured as a ready-to-open **Obsidian vault** (`.obsidian/` config is included with the Excalidraw and Code Viewer plugins):

1. Clone the repository locally:
   ```bash
   git clone https://github.com/knowgaurav/system-design.git
   ```
2. Open **Obsidian → Open folder as vault →** select the cloned `system-design` folder.
3. Start from `README.md` or jump straight into `low-level-design/README.md`, `high-level-design/README.md`, or `concurrency/README.md` to browse problems, notes, and `.excalidraw` diagrams.
4. Use **Graph View**, **Quick Switcher** (`Cmd/Ctrl + O`), and **Backlinks** to navigate across topics, Java implementations, and diagrams seamlessly.

<p align="right">(<a href="#readme-top">back to top</a>)</p>

---

## License

Distributed under the MIT License. See [`LICENSE`](./LICENSE) for more information.

<p align="right">(<a href="#readme-top">back to top</a>)</p>

---

## Contact

Gaurav Singh - [@knowgaurav01](https://twitter.com/knowgaurav01) - knowgaurav01@gmail.com

Project Link: [https://github.com/knowgaurav/system-design](https://github.com/knowgaurav/system-design)

<p align="right">(<a href="#readme-top">back to top</a>)</p>
