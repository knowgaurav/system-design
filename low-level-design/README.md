# Low-Level Design (LLD)

Object-oriented modeling, extensible abstractions, design patterns, and end-to-end machine-coding implementations.

← [Back to Repository Overview](../README.md)

---

## Structure

- **`01-fundamentals/`** — OOP design principles, SOLID, composition vs. inheritance, interface boundaries
- **`02-design-patterns/`** — Creational, structural, and behavioral patterns with real-world scenarios
- **`03-machine-coding/`** — Complete, testable system implementations (e.g., Parking Lot, Splitwise, Elevator, Rate Limiter)
- **`data-structure-and-search/`** — Bounded caches, search indexes, tries, and core data-structure designs (e.g., LRU Cache)

---

## Index

| Topic | Category | Key Concepts | Type |
|---|---|---|---|
| [Design LRU Cache](./data-structure-and-search/design-lru-cache/) | `data-structure-and-search` | O(1) `HashMap` + Doubly Linked List, Sentinel Nodes, `synchronized` | Java 25 Implementation + Tests |
| [Design Autocomplete System](./data-structure-and-search/design-autocomplete-system/) | `data-structure-and-search` | Trie, Strategy, Builder, `ReentrantReadWriteLock`, Fuzzy Search, Sharding | Java 25 Implementation + Demos |
