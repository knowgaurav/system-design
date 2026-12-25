# Low-Level Design (LLD)

Object-oriented modeling, extensible abstractions, design patterns, and end-to-end machine-coding implementations.

← [Back to Repository Overview](../README.md)

---

## Index

Open a problem for a worked example, interview questions, the class diagram and the Java files. Each project includes a local check and a runnable demo. Expand the follow-up snippets separately for revision.

**Course comparison**  The Java listings and the solved editor differ in places. See the source notes for [Parking Lot](./management-systems/design-parking-lot/#interview-revision), [Stack Overflow](./social-and-content-platforms/design-stack-overflow/#interview-revision), [Cricinfo](./social-and-content-platforms/design-cricinfo/#interview-revision), [Car Rental System](./e-commerce-and-booking-systems/design-car-rental-system/#interview-revision). The test classes are local checks. Sample output can vary with the clock, identifiers, randomness and worker order.

**Running the examples**  Use JDK 25 and the Quickstart in each folder. Each problem shares one Java package across its editor folders so package-private classes can collaborate. VS Code may flag the difference between those folders and the package. Run the **LLD: Test and run current problem** task from a topic file to compile the whole project. Spotify’s example includes an extensionless file, which the task handles automatically.

[Games and Puzzles](#games-and-puzzles) | [Data Structures and Search](#data-structures-and-search) | [Managing States](#managing-states) | [Management Systems](#management-systems) | [Social and Content Platforms](#social-and-content-platforms) | [Communication and Messaging](#communication-and-messaging) | [Financial and Payment Systems](#financial-and-payment-systems) | [E-commerce and Booking Systems](#e-commerce-and-booking-systems) | [Developer Tools and Infrastructure](#developer-tools-and-infrastructure)

### Games and Puzzles

| Topic | Category | Key Concepts | Type |
|---|---|---|---|
| [Design Tic Tac Toe](./games-and-puzzles/design-tic-tac-toe/) | `games-and-puzzles` | `Turn order`, `Board validation`, `Win detection` | Java 25 Implementation + Tests |
| [Design Snake and Ladder Game](./games-and-puzzles/design-snake-and-ladder-game/) | `games-and-puzzles` | `Builder`, `Turn rotation`, `Jump lookup` | Java 25 Implementation + Tests |
| [Design Chess Game](./games-and-puzzles/design-chess-game/) | `games-and-puzzles` | `Polymorphism`, `Move validation`, `King safety` | Java 25 Implementation + Tests |

### Data Structures and Search

| Topic | Category | Key Concepts | Type |
|---|---|---|---|
| [Design LRU Cache](./data-structure-and-search/design-lru-cache/) | `data-structure-and-search` | `HashMap`, `Doubly linked list`, `Sentinel nodes`, `synchronized` | Java 25 Implementation + Tests |
| [Design Autocomplete System](./data-structure-and-search/design-autocomplete-system/) | `data-structure-and-search` | `Trie`, `Depth-first search`, `Strategy`, `Builder` | Java 25 Implementation + Tests |
| [Design Simple Search Engine](./data-structure-and-search/design-simple-search-engine/) | `data-structure-and-search` | `Inverted index`, `Term frequency`, `Scoring`, `Ranking` | Java 25 Implementation + Tests |

### Managing States

| Topic | Category | Key Concepts | Type |
|---|---|---|---|
| [Design ATM](./managing-states/design-atm/) | `managing-states` | `State`, `Chain of Responsibility`, `Account consistency` | Java 25 Implementation + Tests |
| [Design Vending Machine](./managing-states/design-vending-machine/) | `managing-states` | `State`, `Inventory`, `Change calculation` | Java 25 Implementation + Tests |
| [Design Elevator System](./managing-states/design-elevator-system/) | `managing-states` | `Dispatch Strategy`, `Sorted sets`, `Observer` | Java 25 Implementation + Tests |
| [Design Traffic Control System](./managing-states/design-traffic-control-system/) | `managing-states` | `State`, `Intersection coordination`, `Observer` | Java 25 Implementation + Tests |
| [Design Coffee Vending Machine](./managing-states/design-coffee-vending-machine/) | `managing-states` | `Factory`, `Decorator`, `Template Method`, `State` | Java 25 Implementation + Tests |

### Management Systems

| Topic | Category | Key Concepts | Type |
|---|---|---|---|
| [Design Parking Lot](./management-systems/design-parking-lot/) | `management-systems` | `Spot allocation`, `Fee Strategy`, `Ticket lifecycle` | Java 25 Implementation + Tests |
| [Design Task Management System](./management-systems/design-task-management-system/) | `management-systems` | `State`, `Subtasks`, `Sorting Strategy`, `Activity history` | Java 25 Implementation + Tests |
| [Design Inventory Management System](./management-systems/design-inventory-management-system/) | `management-systems` | `Warehouse inventory`, `Stock movements`, `Restock Strategy` | Java 25 Implementation + Tests |
| [Design Library Management System](./management-systems/design-library-management-system/) | `management-systems` | `Copy identity`, `State`, `Holds`, `Search Strategy` | Java 25 Implementation + Tests |
| [Design Restaurant Management System](./management-systems/design-restaurant-management-system/) | `management-systems` | `Order item State`, `Observer`, `Bill Decorator` | Java 25 Implementation + Tests |

### Social and Content Platforms

| Topic | Category | Key Concepts | Type |
|---|---|---|---|
| [Design Stack Overflow](./social-and-content-platforms/design-stack-overflow/) | `social-and-content-platforms` | `Voting`, `Observer`, `Reputation`, `Search Strategy` | Java 25 Implementation + Tests |
| [Design Social Network](./social-and-content-platforms/design-social-network/) | `social-and-content-platforms` | `Facade`, `Repositories`, `Feed Strategy`, `Observer` | Java 25 Implementation + Tests |
| [Design Learning Platform](./social-and-content-platforms/design-learning-platform/) | `social-and-content-platforms` | `Composite`, `Enrollment`, `Factory`, `Progress Observer` | Java 25 Implementation + Tests |
| [Design Cricinfo](./social-and-content-platforms/design-cricinfo/) | `social-and-content-platforms` | `Match State`, `Format Strategy`, `Ball events`, `Observer` | Java 25 Implementation + Tests |
| [Design LinkedIn](./social-and-content-platforms/design-linkedin/) | `social-and-content-platforms` | `Builder`, `Connections`, `Observer`, `Feed sorting` | Java 25 Implementation + Tests |
| [Design Spotify](./social-and-content-platforms/design-spotify/) | `social-and-content-platforms` | `Composite`, `Player State`, `Playback Strategy`, `Recommendations` | Java 25 Implementation + Tests |

### Communication and Messaging

| Topic | Category | Key Concepts | Type |
|---|---|---|---|
| [Design Notification System](./communication-and-messaging/design-notification-system/) | `communication-and-messaging` | `Builder`, `Gateway`, `Retry Decorator`, `Executor` | Java 25 Implementation + Tests |
| [Design Pub Sub System](./communication-and-messaging/design-pub-sub-system/) | `communication-and-messaging` | `Publisher and Subscriber`, `Topic registry`, `Replay`, `Acknowledgements` | Java 25 Implementation + Tests |
| [Design Chat Application](./communication-and-messaging/design-chat-application/) | `communication-and-messaging` | `Chat hierarchy`, `Membership`, `Message ordering`, `Read receipts` | Java 25 Implementation + Tests |

### Financial and Payment Systems

| Topic | Category | Key Concepts | Type |
|---|---|---|---|
| [Design Splitwise](./financial-and-payment-systems/design-splitwise/) | `financial-and-payment-systems` | `Split Strategy`, `Balance sheet`, `Debt simplification` | Java 25 Implementation + Tests |
| [Design Payment Gateway](./financial-and-payment-systems/design-payment-gateway/) | `financial-and-payment-systems` | `Processor Factory`, `Template Method`, `Observer`, `Idempotency` | Java 25 Implementation + Tests |
| [Design Online Stock Exchange](./financial-and-payment-systems/design-online-stock-exchange/) | `financial-and-payment-systems` | `Order book`, `Price and time priority`, `Execution Strategy`, `Order State` | Java 25 Implementation + Tests |

### E-commerce and Booking Systems

| Topic | Category | Key Concepts | Type |
|---|---|---|---|
| [Design Amazon Locker](./e-commerce-and-booking-systems/design-amazon-locker/) | `e-commerce-and-booking-systems` | `Locker assignment`, `One-time pickup`, `Expiry` | Java 25 Implementation + Tests |
| [Design Shopping Cart](./e-commerce-and-booking-systems/design-shopping-cart/) | `e-commerce-and-booking-systems` | `Cart lifecycle`, `Discount Strategy`, `Observer` | Java 25 Implementation + Tests |
| [Design Amazon](./e-commerce-and-booking-systems/design-amazon/) | `e-commerce-and-booking-systems` | `Order State`, `Inventory`, `Payment Strategy`, `Observer` | Java 25 Implementation + Tests |
| [Design Movie Booking System](./e-commerce-and-booking-systems/design-movie-booking-system/) | `e-commerce-and-booking-systems` | `Seat locks`, `Expiration`, `Payment Strategy`, `Group booking` | Java 25 Implementation + Tests |
| [Design Car Rental System](./e-commerce-and-booking-systems/design-car-rental-system/) | `e-commerce-and-booking-systems` | `Deferred vehicle assignment`, `Strategy`, `Observer`, `Reservation lifecycle` | Java 25 Implementation + Tests |
| [Design Meeting Scheduler](./e-commerce-and-booking-systems/design-meeting-scheduler/) | `e-commerce-and-booking-systems` | `Time intervals`, `Room selection`, `Recurrence`, `Observer` | Java 25 Implementation + Tests |
| [Design Online Auction System](./e-commerce-and-booking-systems/design-online-auction-system/) | `e-commerce-and-booking-systems` | `Auction lifecycle`, `Bid ordering`, `Observer`, `Reserve price` | Java 25 Implementation + Tests |
| [Design Online Food Delivery Service](./e-commerce-and-booking-systems/design-online-food-delivery-service/) | `e-commerce-and-booking-systems` | `Restaurant search`, `Agent assignment`, `Order lifecycle`, `Observer` | Java 25 Implementation + Tests |
| [Design Ride Hailing Service](./e-commerce-and-booking-systems/design-ride-hailing-service/) | `e-commerce-and-booking-systems` | `Driver matching`, `Trip State`, `Fare Strategy`, `Observer` | Java 25 Implementation + Tests |

### Developer Tools and Infrastructure

| Topic | Category | Key Concepts | Type |
|---|---|---|---|
| [Design Logging Framework](./developer-tools-and-infrastructure/design-logging-framework/) | `developer-tools-and-infrastructure` | `Log levels`, `Appenders`, `Formatting`, `Asynchronous delivery` | Java 25 Implementation + Tests |
| [Design URL Shortener](./developer-tools-and-infrastructure/design-url-shortener/) | `developer-tools-and-infrastructure` | `Key generation`, `Repository`, `Collision handling`, `Observer` | Java 25 Implementation + Tests |
| [Design Rate Limiter](./developer-tools-and-infrastructure/design-rate-limiter/) | `developer-tools-and-infrastructure` | `Fixed window`, `Token bucket`, `Sliding log`, `Per-user quotas` | Java 25 Implementation + Tests |
| [Design In Memory File System](./developer-tools-and-infrastructure/design-in-memory-file-system/) | `developer-tools-and-infrastructure` | `Composite`, `Command`, `Listing Strategy`, `Path traversal` | Java 25 Implementation + Tests |
| [Design Task Scheduler](./developer-tools-and-infrastructure/design-task-scheduler/) | `developer-tools-and-infrastructure` | `Priority queue`, `Scheduling Strategy`, `Worker coordination`, `Retry` | Java 25 Implementation + Tests |
| [Design Version Control System](./developer-tools-and-infrastructure/design-version-control-system/) | `developer-tools-and-infrastructure` | `Composite snapshot`, `Commit history`, `Branch pointers`, `Merge` | Java 25 Implementation + Tests |

## Structure

Each category contains one directory per interview question. Java packages live under `com.systemdesign.lld`, with separate `src/main/java` and `src/test/java` source roots. The VS Code workspace registers both roots for every project.
