# Design Online Auction System

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Bid history, reserve price

Collect ascending bids until a fixed deadline, then award the item only if the reserve was met.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class AuctionSystemDemo {
        +main()
    }
    class Auction {
        +bid()
        +history()
        +close()
        +observe()
    }
    class AuctionService {
        +list()
        +offer()
    }
    class Bid
    class User
    class AuctionObserver
    class AuctionState
    AuctionSystemDemo ..> Auction
    Auction ..> Bid
    Auction ..> AuctionObserver
    Auction ..> AuctionState
    AuctionService ..> Auction
    AuctionService ..> Bid
    AuctionService ..> User
    AuctionObserver ..> Bid
```

### Rules and scope

The seller cannot bid. Earlier timestamps and equal amounts are rejected. The closing instant is excluded from bidding. Closing below reserve yields no winner.

## Complexity and Trade-offs

Appending a manual bid takes amortized O(1) time before observer delivery. Closing takes O(1) time. Returning a history snapshot copies all B bids.

## Extensions

Automatic proxy bids, reserve enforcement and observer updates.

Proxy bidding ranks private ceilings by value and arrival order. The displayed price is at most one unit above the runner-up and never exceeds the winner’s ceiling. The reserve is applied when affordable.

## Concurrency and Thread Safety

The auction monitor serializes offers and closing. Proxy maxima and the highest visible bid change atomically. Callbacks run after release.

## Test Coverage

- **Behavior**  [`winningBid`](./src/test/java/com/systemdesign/lld/auction/AuctionTest.java), [`belowReserve`](./src/test/java/com/systemdesign/lld/auction/AuctionTest.java), [`noBidders`](./src/test/java/com/systemdesign/lld/auction/AuctionTest.java), [`proxyPrice`](./src/test/java/com/systemdesign/lld/auction/AuctionTest.java), [`reserve`](./src/test/java/com/systemdesign/lld/auction/AuctionTest.java), [`listingAndBids`](./src/test/java/com/systemdesign/lld/auction/AuctionTest.java)
- **Concurrency**  [`competingBids`](./src/main/java/com/systemdesign/lld/auction/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`AuctionService.java`](./src/main/java/com/systemdesign/lld/auction/AuctionService.java)
- [`AuctionSystemDemo.java`](./src/main/java/com/systemdesign/lld/auction/AuctionSystemDemo.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/auction/concurrency/ConcurrencyDemo.java)

**enums**

- [`AuctionState.java`](./src/main/java/com/systemdesign/lld/auction/enums/AuctionState.java)

**models**

- [`Auction.java`](./src/main/java/com/systemdesign/lld/auction/models/Auction.java)
- [`Bid.java`](./src/main/java/com/systemdesign/lld/auction/models/Bid.java)
- [`User.java`](./src/main/java/com/systemdesign/lld/auction/models/User.java)

**observer**

- [`AuctionObserver.java`](./src/main/java/com/systemdesign/lld/auction/observer/AuctionObserver.java)

**tests**

- [`AuctionTest.java`](./src/test/java/com/systemdesign/lld/auction/AuctionTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.auction.AuctionTest
java -cp out com.systemdesign.lld.auction.AuctionSystemDemo
java -cp out com.systemdesign.lld.auction.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] winningBid
  [PASS] belowReserve
  [PASS] noBidders
  [PASS] proxyPrice
  [PASS] reserve
  [PASS] competingBids
  [PASS] listingAndBids
Results: 7 passed, 0 failed
Bid[bidder=A, amount=50, placed=1970-01-01T00:00:00Z]
Bid[bidder=A, amount=101, placed=1970-01-01T00:00:00Z]
Verified competingBids
```
