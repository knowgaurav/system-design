# Low-Level Design (LLD)

Object-oriented modeling, extensible abstractions, design patterns, and end-to-end machine-coding implementations.

← [Back to Repository Overview](../README.md)

---

## Index

The 43 Java 25 projects build independently with the JDK. Each topic links to its source files and includes a design diagram, trade-offs, run commands and test output. The 41 additions include a main demo and a separate concurrency demo. Look under Extensions and Concurrency and Thread Safety in each topic for follow-up behavior and tests.

[Games and Puzzles](#games-and-puzzles) | [Data Structures and Search](#data-structures-and-search) | [Managing States](#managing-states) | [Management Systems](#management-systems) | [Social and Content Platforms](#social-and-content-platforms) | [Communication and Messaging](#communication-and-messaging) | [Financial and Payment Systems](#financial-and-payment-systems) | [E-commerce and Booking Systems](#e-commerce-and-booking-systems) | [Developer Tools and Infrastructure](#developer-tools-and-infrastructure)

### Games and Puzzles

| Topic | Category | Key Concepts | Type |
|---|---|---|---|
| [Design Tic Tac Toe](./games-and-puzzles/design-tic-tac-toe/) | `games-and-puzzles` | Signed counters, turn validation | Java 25 Implementation + Tests |
| [Design Snake and Ladder Game](./games-and-puzzles/design-snake-and-ladder-game/) | `games-and-puzzles` | Board mapping, injected die | Java 25 Implementation + Tests |
| [Design Chess Game](./games-and-puzzles/design-chess-game/) | `games-and-puzzles` | Move simulation, attack detection | Java 25 Implementation + Tests |

### Data Structures and Search

| Topic | Category | Key Concepts | Type |
|---|---|---|---|
| [Design LRU Cache](./data-structure-and-search/design-lru-cache/) | `data-structure-and-search` | O(1) `HashMap` + Doubly Linked List, Sentinel Nodes, `synchronized` | Java 25 Implementation + Tests |
| [Design Autocomplete System](./data-structure-and-search/design-autocomplete-system/) | `data-structure-and-search` | Trie, Strategy, Builder, `ReentrantReadWriteLock`, Fuzzy Search, Sharding | Java 25 Implementation + Tests |
| [Design Simple Search Engine](./data-structure-and-search/design-simple-search-engine/) | `data-structure-and-search` | Positional index, TF-IDF, BM25, phrase search | Java 25 Implementation + Tests |

### Managing States

| Topic | Category | Key Concepts | Type |
|---|---|---|---|
| [Design ATM](./managing-states/design-atm/) | `managing-states` | Session state, bank adapter | Java 25 Implementation + Tests |
| [Design Vending Machine](./managing-states/design-vending-machine/) | `managing-states` | Transaction state, refunds | Java 25 Implementation + Tests |
| [Design Elevator System](./managing-states/design-elevator-system/) | `managing-states` | Nearest car, ordered stops | Java 25 Implementation + Tests |
| [Design Traffic Control System](./managing-states/design-traffic-control-system/) | `managing-states` | State machine, timed phases | Java 25 Implementation + Tests |
| [Design Coffee Vending Machine](./managing-states/design-coffee-vending-machine/) | `managing-states` | Recipe decorators, atomic stock checks, card authorization | Java 25 Implementation + Tests |

### Management Systems

| Topic | Category | Key Concepts | Type |
|---|---|---|---|
| [Design Parking Lot](./management-systems/design-parking-lot/) | `management-systems` | Best fit, ticket lifecycle | Java 25 Implementation + Tests |
| [Design Task Management System](./management-systems/design-task-management-system/) | `management-systems` | Immutable tasks, workflow | Java 25 Implementation + Tests |
| [Design Inventory Management System](./management-systems/design-inventory-management-system/) | `management-systems` | Stock holds, fulfillment | Java 25 Implementation + Tests |
| [Design Library Management System](./management-systems/design-library-management-system/) | `management-systems` | Copy catalog, loan policy | Java 25 Implementation + Tests |
| [Design Restaurant Management System](./management-systems/design-restaurant-management-system/) | `management-systems` | Table allocation, FIFO orders | Java 25 Implementation + Tests |

### Social and Content Platforms

| Topic | Category | Key Concepts | Type |
|---|---|---|---|
| [Design Stack Overflow](./social-and-content-platforms/design-stack-overflow/) | `social-and-content-platforms` | Tags, voting, acceptance | Java 25 Implementation + Tests |
| [Design Social Network](./social-and-content-platforms/design-social-network/) | `social-and-content-platforms` | Directed follows, pull feed | Java 25 Implementation + Tests |
| [Design Learning Platform](./social-and-content-platforms/design-learning-platform/) | `social-and-content-platforms` | Enrollment, lesson progress | Java 25 Implementation + Tests |
| [Design Cricinfo](./social-and-content-platforms/design-cricinfo/) | `social-and-content-platforms` | Ball events, innings transitions | Java 25 Implementation + Tests |
| [Design LinkedIn](./social-and-content-platforms/design-linkedin/) | `social-and-content-platforms` | Connection graph, mutual contacts | Java 25 Implementation + Tests |
| [Design Spotify](./social-and-content-platforms/design-spotify/) | `social-and-content-platforms` | Playlist snapshots, playback queue | Java 25 Implementation + Tests |

### Communication and Messaging

| Topic | Category | Key Concepts | Type |
|---|---|---|---|
| [Design Notification System](./communication-and-messaging/design-notification-system/) | `communication-and-messaging` | Channel adapters, fallback, deduplication | Java 25 Implementation + Tests |
| [Design Pub Sub System](./communication-and-messaging/design-pub-sub-system/) | `communication-and-messaging` | Generics, subscriber snapshots | Java 25 Implementation + Tests |
| [Design Chat Application](./communication-and-messaging/design-chat-application/) | `communication-and-messaging` | Message sequence, read cursors | Java 25 Implementation + Tests |

### Financial and Payment Systems

| Topic | Category | Key Concepts | Type |
|---|---|---|---|
| [Design Splitwise](./financial-and-payment-systems/design-splitwise/) | `financial-and-payment-systems` | Net balances, greedy settlement | Java 25 Implementation + Tests |
| [Design Payment Gateway](./financial-and-payment-systems/design-payment-gateway/) | `financial-and-payment-systems` | Processor adapters, idempotency, partial refunds | Java 25 Implementation + Tests |
| [Design Online Stock Exchange](./financial-and-payment-systems/design-online-stock-exchange/) | `financial-and-payment-systems` | Priority queues, price-time matching | Java 25 Implementation + Tests |

### E-commerce and Booking Systems

| Topic | Category | Key Concepts | Type |
|---|---|---|---|
| [Design Amazon Locker](./e-commerce-and-booking-systems/design-amazon-locker/) | `e-commerce-and-booking-systems` | Best fit, expiring pickup codes | Java 25 Implementation + Tests |
| [Design Shopping Cart](./e-commerce-and-booking-systems/design-shopping-cart/) | `e-commerce-and-booking-systems` | Line items, discount strategy | Java 25 Implementation + Tests |
| [Design Amazon](./e-commerce-and-booking-systems/design-amazon/) | `e-commerce-and-booking-systems` | Atomic checkout, order lifecycle | Java 25 Implementation + Tests |
| [Design Movie Booking System](./e-commerce-and-booking-systems/design-movie-booking-system/) | `e-commerce-and-booking-systems` | Seat holds, expiration | Java 25 Implementation + Tests |
| [Design Car Rental System](./e-commerce-and-booking-systems/design-car-rental-system/) | `e-commerce-and-booking-systems` | Date intervals, rental pricing | Java 25 Implementation + Tests |
| [Design Meeting Scheduler](./e-commerce-and-booking-systems/design-meeting-scheduler/) | `e-commerce-and-booking-systems` | Calendar conflicts, room capacity | Java 25 Implementation + Tests |
| [Design Online Auction System](./e-commerce-and-booking-systems/design-online-auction-system/) | `e-commerce-and-booking-systems` | Bid history, reserve price | Java 25 Implementation + Tests |
| [Design Online Food Delivery Service](./e-commerce-and-booking-systems/design-online-food-delivery-service/) | `e-commerce-and-booking-systems` | Menu pricing, delivery workflow | Java 25 Implementation + Tests |
| [Design Ride Hailing Service](./e-commerce-and-booking-systems/design-ride-hailing-service/) | `e-commerce-and-booking-systems` | Nearest driver, trip lifecycle | Java 25 Implementation + Tests |

### Developer Tools and Infrastructure

| Topic | Category | Key Concepts | Type |
|---|---|---|---|
| [Design Logging Framework](./developer-tools-and-infrastructure/design-logging-framework/) | `developer-tools-and-infrastructure` | Appender fan-out, lazy evaluation | Java 25 Implementation + Tests |
| [Design URL Shortener](./developer-tools-and-infrastructure/design-url-shortener/) | `developer-tools-and-infrastructure` | Base62, aliases, expiry | Java 25 Implementation + Tests |
| [Design Rate Limiter](./developer-tools-and-infrastructure/design-rate-limiter/) | `developer-tools-and-infrastructure` | Sliding window, monotonic clock | Java 25 Implementation + Tests |
| [Design In Memory File System](./developer-tools-and-infrastructure/design-in-memory-file-system/) | `developer-tools-and-infrastructure` | Directory tree, ordered children | Java 25 Implementation + Tests |
| [Design Task Scheduler](./developer-tools-and-infrastructure/design-task-scheduler/) | `developer-tools-and-infrastructure` | Deadline heap, priority workers, retries and recovery | Java 25 Implementation + Tests |
| [Design Version Control System](./developer-tools-and-infrastructure/design-version-control-system/) | `developer-tools-and-infrastructure` | Immutable snapshots, branches, three-way merge | Java 25 Implementation + Tests |

## Structure

Each category contains one directory per interview question. Java packages live under `com.systemdesign.lld`, with separate `src/main/java` and `src/test/java` source roots. The VS Code workspace registers both roots for every project.
