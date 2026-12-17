# Design Online Stock Exchange

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Priority queues, price-time matching

Match buy and sell limit orders for one symbol and report trades and any unfilled quantity.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class StockBrokerageSystemDemo {
        +main()
    }
    class StockBrokerageSystem {
        +open()
        +watch()
        +place()
        +quote()
    }
    class OrderBuilder {
        +buy()
        +sell()
        +limit()
        +stop()
    }
    class Account {
        +units()
        +cash()
        +realized()
        +fill()
    }
    class Order {
        +triggered()
        +type()
    }
    class OrderBook {
        +submit()
        +cancel()
    }
    class StockExchange {
        +book()
    }
    class TransactionType
    StockBrokerageSystemDemo ..> StockBrokerageSystem
    StockBrokerageSystemDemo ..> OrderBuilder
    StockBrokerageSystem ..> Account
    StockBrokerageSystem ..> Order
    StockBrokerageSystem ..> TransactionType
    OrderBuilder ..> Order
    OrderBuilder ..> TransactionType
    Account ..> TransactionType
    Order ..> TransactionType
    OrderBook ..> Order
    OrderBook ..> TransactionType
    StockExchange ..> OrderBook
```

### Rules and scope

A crossing order trades at the resting order’s price. Earlier orders win ties at the same price. Unfilled quantities remain on the book until matched or cancelled.

## Complexity and Trade-offs

With N resting orders, inserting costs O(log N) and sweeping K orders costs O((K + 1) log N). Cancellation scans the heaps in O(N) because IDs have no secondary index.

## Extensions

Market and limit execution, stop orders, cost basis, realized profit, watchlists and price alerts.

The exchange keeps its price-time book. The brokerage separately simulates filling at a quoted market price. Sell stops activate at or below the trigger and a triggered limit stays open until its floor is met.

## Concurrency and Thread Safety

Order placement, cancellation and price triggers serialize on the brokerage. Account fills check funds and shares before mutation. Quote callbacks run outside the brokerage lock.

## Test Coverage

- **Behavior**  [`priceTimeAndPartialFill`](./src/test/java/com/systemdesign/lld/stockexchange/OrderBookTest.java), [`uncrossedOrders`](./src/test/java/com/systemdesign/lld/stockexchange/OrderBookTest.java), [`buyPriority`](./src/test/java/com/systemdesign/lld/stockexchange/OrderBookTest.java), [`stopLimit`](./src/test/java/com/systemdesign/lld/stockexchange/OrderBookTest.java), [`cashLimit`](./src/test/java/com/systemdesign/lld/stockexchange/OrderBookTest.java), [`symbolIsolation`](./src/test/java/com/systemdesign/lld/stockexchange/OrderBookTest.java)
- **Concurrency**  [`oversell`](./src/main/java/com/systemdesign/lld/stockexchange/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`StockBrokerageSystem.java`](./src/main/java/com/systemdesign/lld/stockexchange/StockBrokerageSystem.java)
- [`StockBrokerageSystemDemo.java`](./src/main/java/com/systemdesign/lld/stockexchange/StockBrokerageSystemDemo.java)
- [`StockExchange.java`](./src/main/java/com/systemdesign/lld/stockexchange/StockExchange.java)

**builder**

- [`OrderBuilder.java`](./src/main/java/com/systemdesign/lld/stockexchange/builder/OrderBuilder.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/stockexchange/concurrency/ConcurrencyDemo.java)

**enums**

- [`OrderStatus.java`](./src/main/java/com/systemdesign/lld/stockexchange/enums/OrderStatus.java)
- [`OrderType.java`](./src/main/java/com/systemdesign/lld/stockexchange/enums/OrderType.java)
- [`TransactionType.java`](./src/main/java/com/systemdesign/lld/stockexchange/enums/TransactionType.java)

**exceptions**

- [`InsufficientFundsException.java`](./src/main/java/com/systemdesign/lld/stockexchange/exceptions/InsufficientFundsException.java)
- [`InsufficientStockException.java`](./src/main/java/com/systemdesign/lld/stockexchange/exceptions/InsufficientStockException.java)

**extensions**

- [`Execution.java`](./src/main/java/com/systemdesign/lld/stockexchange/extensions/Execution.java)

**models**

- [`Account.java`](./src/main/java/com/systemdesign/lld/stockexchange/models/Account.java)
- [`Order.java`](./src/main/java/com/systemdesign/lld/stockexchange/models/Order.java)
- [`OrderBook.java`](./src/main/java/com/systemdesign/lld/stockexchange/models/OrderBook.java)
- [`Stock.java`](./src/main/java/com/systemdesign/lld/stockexchange/models/Stock.java)
- [`Trade.java`](./src/main/java/com/systemdesign/lld/stockexchange/models/Trade.java)
- [`User.java`](./src/main/java/com/systemdesign/lld/stockexchange/models/User.java)

**observer**

- [`StockObserver.java`](./src/main/java/com/systemdesign/lld/stockexchange/observer/StockObserver.java)

**states**

- [`CancelledState.java`](./src/main/java/com/systemdesign/lld/stockexchange/states/CancelledState.java)
- [`FailedState.java`](./src/main/java/com/systemdesign/lld/stockexchange/states/FailedState.java)
- [`FilledState.java`](./src/main/java/com/systemdesign/lld/stockexchange/states/FilledState.java)
- [`OpenState.java`](./src/main/java/com/systemdesign/lld/stockexchange/states/OpenState.java)
- [`OrderState.java`](./src/main/java/com/systemdesign/lld/stockexchange/states/OrderState.java)
- [`PartiallyFilledState.java`](./src/main/java/com/systemdesign/lld/stockexchange/states/PartiallyFilledState.java)

**strategy**

- [`ExecutionStrategy.java`](./src/main/java/com/systemdesign/lld/stockexchange/strategy/ExecutionStrategy.java)
- [`LimitOrderStrategy.java`](./src/main/java/com/systemdesign/lld/stockexchange/strategy/LimitOrderStrategy.java)
- [`MarketOrderStrategy.java`](./src/main/java/com/systemdesign/lld/stockexchange/strategy/MarketOrderStrategy.java)

**tests**

- [`OrderBookTest.java`](./src/test/java/com/systemdesign/lld/stockexchange/OrderBookTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.stockexchange.OrderBookTest
java -cp out com.systemdesign.lld.stockexchange.StockBrokerageSystemDemo
java -cp out com.systemdesign.lld.stockexchange.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] priceTimeAndPartialFill
  [PASS] uncrossedOrders
  [PASS] buyPriority
  [PASS] stopLimit
  [PASS] cashLimit
  [PASS] oversell
  [PASS] symbolIsolation
Results: 7 passed, 0 failed
XYZ reached 100
Realized = -30
Verified oversell
```
