# Design Online Auction System

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Auction lifecycle`, `Bid ordering`, `Observer`, `Reserve price`

`AuctionService` coordinates listing and closure. `Auction` owns its deadline, bids and state. `AuctionObserver` lets interested users receive updates when the auction changes.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-online-auction-system#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  The current bid is 100. Bids of 110 and 105 arrive together. If 110 commits first, 105 must fail against the new highest bid, even if it first read 100.

**Trace the demo** · [AuctionSystemDemo](./src/main/java/com/systemdesign/lld/auction/AuctionSystemDemo.java)

The auction is scheduled for ten seconds. The demo waits about 3.5 seconds before trying the last bid. Bob’s bid of 200 can therefore succeed.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **What makes a bid valid?** | Verify the auction is active, the deadline has not passed and the amount beats the current threshold. Perform the checks and update together. |
| **How does a reserve differ from the starting price?** | The starting price sets the opening threshold. The reserve decides whether the highest qualifying bid is sufficient to sell when the auction ends. |
| **Why distinguish proxy limits from visible bids?** | The proxy maximum is private authority to bid up to a ceiling. The visible price should rise only as competition requires. |
| **How should a bid arriving at closure be handled?** | Check the deadline and auction state under the same lock as the bid update. Once the winner is fixed, later requests cannot change it. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class AuctionState {
        <<enumeration>>
        ACTIVE
        CLOSED
    }

    class AuctionObserver {
        <<interface>>
        +onUpdate(Auction auction, String message) void
    }

    class Bid {
        -User bidder
        -BigDecimal amount
        -LocalDateTime timestamp
        +compareTo(Bid other) int
    }

    class User {
        -String id
        -String name
        +onUpdate(Auction auction, String message) void
    }

    class Auction {
        -String id
        -String itemName
        -String description
        -BigDecimal startingPrice
        -LocalDateTime endTime
        -List~Bid~ bids
        -Set~AuctionObserver~ observers
        -AuctionState state
        -Bid winningBid
        +placeBid(User bidder, BigDecimal amount) void
        +endAuction() void
        +getHighestBid() Bid
        +isActive() boolean
    }

    class AuctionService {
        -AuctionService instance
        -Map~String, User~ users
        -Map~String, Auction~ auctions
        -ScheduledExecutorService scheduler
        +getInstance() AuctionService
        +createUser(String name) User
        +createAuction(String itemName, String description, BigDecimal startingPrice, LocalDateTime endTime) Auction
        +placeBid(String auctionId, String bidderId, BigDecimal amount) void
        +endAuction(String auctionId) void
        +shutdown() void
    }

    AuctionObserver <|.. User : implements
    Auction o--> AuctionObserver : observers
    Auction *--> Bid : bids
    Auction --> AuctionState : state
    Bid --> User : bidder
    AuctionService o--> User : manages
    AuctionService o--> Auction : manages
    AuctionService ..> Bid : uses
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Read a tracked winning bid | $O(1)$ | $O(1)$ | The auction retains its winning bid. |
| Notify bidders | $O(S)$ | $O(1)$ | Visit S observers, excluding callback work. |

---

## Project Layout

```text
design-online-auction-system/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/auction/
    │   ├── enums/
    │   │   └── AuctionState.java     # ACTIVE, CLOSED
    │   ├── models/
    │   │   ├── Auction.java          # placeBid(), endAuction()
    │   │   ├── Bid.java              # Comparable · compareTo()
    │   │   └── User.java             # AuctionObserver · onUpdate()
    │   ├── observer/
    │   │   └── AuctionObserver.java  # onUpdate()
    │   ├── AuctionService.java       # createUser(), createAuction()
    │   └── AuctionSystemDemo.java    # Run the course scenarios
    └── test/java/com/systemdesign/lld/auction/
        └── AuctionTest.java          # Winning bid after explicit close
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `enums` | [AuctionState.java](./src/main/java/com/systemdesign/lld/auction/enums/AuctionState.java) |
| `models` | [Auction.java](./src/main/java/com/systemdesign/lld/auction/models/Auction.java) · [Bid.java](./src/main/java/com/systemdesign/lld/auction/models/Bid.java) · [User.java](./src/main/java/com/systemdesign/lld/auction/models/User.java) |
| `observer` | [AuctionObserver.java](./src/main/java/com/systemdesign/lld/auction/observer/AuctionObserver.java) |
| Main | [AuctionService.java](./src/main/java/com/systemdesign/lld/auction/AuctionService.java) · [AuctionSystemDemo.java](./src/main/java/com/systemdesign/lld/auction/AuctionSystemDemo.java) |
| Local test | [AuctionTest.java](./src/test/java/com/systemdesign/lld/auction/AuctionTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-online-auction-system#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-online-auction-system#5-run-and-test)

The local test closes the auction explicitly before checking the winner.

From this folder, run the local check for **winning bid after explicit close** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.auction.AuctionTest
java -cp "$classes" com.systemdesign.lld.auction.AuctionSystemDemo
```

<details>
<summary>Sample output from one run</summary>

```text
SUCCESS: Sam placed a bid of $12.00 on 'Item'.

AUCTION FOR 'ITEM' HAS ENDED. WINNER IS SAM WITH A BID OF $12.00!
--- Notification for Sam ---
Auction: Item
Message: Auction for 'Item' has ended. Winner is Sam with a bid of $12.00!
---------------------------

Passed — Winning bid after explicit close

=============================================
        Online Auction System Demo           
=============================================
New auction created for 'Vintage Laptop' (ID: 64906c80-8d84-4e3b-8e77-c7d184e893ab), ending at 2026-12-28T13:04:44.786140.

SUCCESS: Alice placed a bid of $110.00 on 'Vintage Laptop'.
SUCCESS: Bob placed a bid of $120.00 on 'Vintage Laptop'.
--- Notification for Alice ---
Auction: Vintage Laptop
Message: You have been outbid on 'Vintage Laptop'! The new highest bid is $120.00.
---------------------------

SUCCESS: Carol placed a bid of $125.00 on 'Vintage Laptop'.
--- Notification for Bob ---
Auction: Vintage Laptop
Message: You have been outbid on 'Vintage Laptop'! The new highest bid is $125.00.
---------------------------

SUCCESS: Alice placed a bid of $150.00 on 'Vintage Laptop'.
--- Notification for Carol ---
Auction: Vintage Laptop
Message: You have been outbid on 'Vintage Laptop'! The new highest bid is $150.00.
---------------------------


--- Waiting for auction to end automatically... ---

--- Post-Auction Information ---
The auction ended with no winner.

Full Bid History:
Bidder: Alice, Amount: 110.00, Time: 2026-12-28T13:04:34.801881
Bidder: Bob, Amount: 120.00, Time: 2026-12-28T13:04:35.314127
Bidder: Carol, Amount: 125.00, Time: 2026-12-28T13:04:35.819643
Bidder: Alice, Amount: 150.00, Time: 2026-12-28T13:04:36.323137

--- Attempting to bid on an ended auction ---
SUCCESS: Bob placed a bid of $200.00 on 'Vintage Laptop'.
--- Notification for Alice ---
Auction: Vintage Laptop
Message: You have been outbid on 'Vintage Laptop'! The new highest bid is $200.00.
---------------------------


AUCTION FOR 'VINTAGE LAPTOP' HAS ENDED. WINNER IS BOB WITH A BID OF $200.00!
--- Notification for Bob ---
Auction: Vintage Laptop
Message: Auction for 'Vintage Laptop' has ended. Winner is Bob with a bid of $200.00!
---------------------------

--- Notification for Alice ---
Auction: Vintage Laptop
Message: Auction for 'Vintage Laptop' has ended. Winner is Bob with a bid of $200.00!
---------------------------

--- Notification for Carol ---
Auction: Vintage Laptop
Message: Auction for 'Vintage Laptop' has ended. Winner is Bob with a bid of $200.00!
---------------------------
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-online-auction-system#6-concurrency-and-thread-safety)

`placeBid` and `endAuction` share the auction monitor. The closing operation and a final bid must agree on the winner before subscribers receive the result.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
public synchronized void placeBid(User bidder, BigDecimal amount) {

    Bid highestBid = getHighestBid();
    BigDecimal currentMaxAmount = (highestBid == null) ? startingPrice : highestBid.getAmount();
    if (amount.compareTo(currentMaxAmount) <= 0) {
        throw new IllegalArgumentException("Bid must be higher than the current highest bid.");
    }
    bids.add(new Bid(bidder, amount));

}
```

```java
public synchronized void placeBid(User bidder, BigDecimal amount) {
    if (state != AuctionState.ACTIVE) {
        throw new IllegalStateException("Auction is not active.");
    }
    if (LocalDateTime.now().isAfter(endTime)) {
        endAuction();
        throw new IllegalStateException("Auction has already ended.");
    }

}

public synchronized void endAuction() {
    if (state != AuctionState.ACTIVE) {
        return;
    }
    state = AuctionState.CLOSED;
    winningBid = getHighestBid();

}
```

```java
private void notifyAllObservers(String message) {
    for (AuctionObserver observer : observers) {
        observer.onUpdate(this, message);
    }
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-online-auction-system#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Proxy (Automatic) Bidding</summary>

```java
private final Map<User, BigDecimal> proxyMaximums = new HashMap<>();
private static final BigDecimal INCREMENT = new BigDecimal("1.00");

public synchronized void setProxyBid(User bidder, BigDecimal maxAmount) {
    proxyMaximums.put(bidder, maxAmount);
    triggerProxyBids();
}

private void triggerProxyBids() {
    Bid highest = getHighestBid();
    BigDecimal current = (highest == null) ? startingPrice : highest.getAmount();
    for (Map.Entry<User, BigDecimal> e : proxyMaximums.entrySet()) {
        boolean alreadyLeading = highest != null && highest.getBidder().equals(e.getKey());
        if (!alreadyLeading && e.getValue().compareTo(current) > 0) {
            placeBid(e.getKey(), current.add(INCREMENT).min(e.getValue()));
            return;
        }
    }
}
```

</details>

<details>
<summary>Reserve Price</summary>

```java
private final BigDecimal reservePrice;

public synchronized void endAuction() {
    if (state != AuctionState.ACTIVE) return;
    state = AuctionState.CLOSED;
    Bid highest = getHighestBid();
    boolean reserveMet = reservePrice == null
            || (highest != null && highest.getAmount().compareTo(reservePrice) >= 0);
    if (reserveMet) {
        winningBid = highest;
        notifyAllObservers("Auction ended. Winner: " + highest.getBidder().getName());
    } else {
        winningBid = null;
        notifyAllObservers("Auction ended. Reserve price was not met; item unsold.");
    }
}
```

</details>
