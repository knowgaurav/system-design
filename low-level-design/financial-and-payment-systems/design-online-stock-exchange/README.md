# Design Online Stock Exchange

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Order book`, `Price and time priority`, `Execution Strategy`, `Order State`

`StockExchange` keeps an `OrderBook` per symbol. `ExecutionStrategy` decides whether prices match. Each `Trade` consumes part or all of an order, and `OrderState` controls its remaining lifecycle.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-online-stock-exchange#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  A buy limit of 105 for ten shares meets four shares at 100 and three at 103. Seven fill. Three remain open because the next seller wants 106.

**Trace the demo** · [StockBrokerageSystemDemo](./src/main/java/com/systemdesign/lld/stockexchange/StockBrokerageSystemDemo.java)

Alice’s buy order fills completely while Bob’s sell order retains an unmatched quantity. Cancelling Alice’s filled order leaves it `FILLED`.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **How does a market order differ from a limit order?** | A market order accepts available prices. A limit buyer cannot pay more than the limit, and a limit seller cannot receive less. |
| **Can you cancel a partially filled order?** | Only its outstanding quantity can be cancelled. The trades already executed and their account effects remain valid. |
| **What if a match races with cancellation?** | Serialize both changes against the same book and recheck remaining quantity. The same shares cannot be filled and cancelled twice. |
| **What changes when a stop price is crossed?** | A stop-loss order becomes a market order. A stop-limit order becomes a limit order and can remain unfilled if the price moves beyond its limit. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class OrderType {
        <<enumeration>>
        MARKET
        LIMIT
    }

    class TransactionType {
        <<enumeration>>
        BUY
        SELL
    }

    class OrderStatus {
        <<enumeration>>
        OPEN
        PARTIALLY_FILLED
        FILLED
        CANCELLED
        FAILED
    }

    class Account {
        -double balance
        -Map~String, Integer~ portfolio
        +debit(double amount) void
        +credit(double amount) void
        +addStock(String symbol, int quantity) void
        +removeStock(String symbol, int quantity) void
        +getStockQuantity(String symbol) int
    }

    class StockObserver {
        <<interface>>
        +update(Stock stock) void
    }

    class Stock {
        -String symbol
        -double price
        -List~StockObserver~ observers
        +setPrice(double newPrice) void
        +addObserver(StockObserver observer) void
    }

    class User {
        -String userId
        -String name
        -Account account
        +update(Stock stock) void
        +orderStatusUpdate(Order order) void
    }

    class Order {
        -String orderId
        -OrderType type
        -TransactionType transactionType
        -int quantity
        -double price
        -OrderStatus status
        -OrderState currentState
        -ExecutionStrategy executionStrategy
        +cancel() void
        +setState(OrderState state) void
    }

    class OrderBuilder {
        -User user
        -Stock stock
        -OrderType type
        -TransactionType transactionType
        -int quantity
        -double price
        +forUser(User user) OrderBuilder
        +withStock(Stock stock) OrderBuilder
        +buy(int quantity) OrderBuilder
        +sell(int quantity) OrderBuilder
        +atMarketPrice() OrderBuilder
        +withLimit(double limitPrice) OrderBuilder
        +build() Order
    }

    class ExecutionStrategy {
        <<interface>>
        +canExecute(Order order, double marketPrice) boolean
    }

    class MarketOrderStrategy {
        +canExecute(Order order, double marketPrice) boolean
    }

    class LimitOrderStrategy {
        +canExecute(Order order, double marketPrice) boolean
    }

    class OrderState {
        <<interface>>
        +cancel(Order order) void
    }

    class OpenState {
        +cancel(Order order) void
    }

    class FilledState {
        +cancel(Order order) void
    }

    class CancelledState {
        +cancel(Order order) void
    }

    class PartiallyFilledState {
        +cancel(Order order) void
    }

    class FailedState {
        +cancel(Order order) void
    }

    class OrderBook {
        -String symbol
        -List~Order~ buyOrders
        -List~Order~ sellOrders
        +addBuyOrder(Order order) void
        +addSellOrder(Order order) void
        +removeOrder(Order order) void
        +getBestBuy() Order
        +getBestSell() Order
    }

    class Trade {
        -String tradeId
        -User buyer
        -User seller
        -Stock stock
        -int quantity
        -double price
    }

    class StockExchange {
        -StockExchange instance
        -Map~String, OrderBook~ orderBooks
        -List~Trade~ tradeHistory
        +getInstance() StockExchange
        +placeBuyOrder(Order order) void
        +placeSellOrder(Order order) void
        +cancelOrder(Order order) void
        +getTradeHistory() List~Trade~
    }

    class StockBrokerageSystem {
        -StockBrokerageSystem instance
        -Map~String, User~ users
        -Map~String, Stock~ stocks
        +getInstance() StockBrokerageSystem
        +registerUser(String name, double initialAmount) User
        +addStock(String symbol, double initialPrice) Stock
        +placeBuyOrder(Order order) void
        +placeSellOrder(Order order) void
        +cancelOrder(Order order) void
    }

    StockObserver <|.. User
    User *-- Account
    Stock o--> StockObserver
    Order --> User
    Order --> Stock
    Order --> OrderState
    Order --> ExecutionStrategy
    OrderBuilder ..> Order
    ExecutionStrategy <|.. MarketOrderStrategy
    ExecutionStrategy <|.. LimitOrderStrategy
    OrderState <|.. OpenState
    OrderState <|.. FilledState
    OrderState <|.. CancelledState
    OrderState <|.. PartiallyFilledState
    OrderState <|.. FailedState
    StockExchange --> OrderBook
    OrderBook o--> Order
    StockExchange --> Trade
    Trade --> User
    Trade --> Stock
    StockBrokerageSystem --> User
    StockBrokerageSystem --> Stock
    StockBrokerageSystem --> StockExchange
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Find a book | $O(1)$ | $O(1)$ | Expected lookup by symbol. |
| Find the best quote by scanning | $O(N)$ | $O(1)$ | N entries on one side when the list is unsorted. |
| Read trade history | $O(T)$ | $O(T)$ | Return a snapshot of T trades. |

---

## Project Layout

```text
design-online-stock-exchange/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/stockexchange/
    │   ├── builder/
    │   │   └── OrderBuilder.java                # forUser(), withStock()
    │   ├── enums/
    │   │   ├── OrderStatus.java                 # OPEN, PARTIALLY_FILLED, FILLED, CANCELLED …
    │   │   ├── OrderType.java                   # MARKET, LIMIT
    │   │   └── TransactionType.java             # BUY, SELL
    │   ├── exceptions/
    │   │   ├── InsufficientFundsException.java  # Debit exceeds available cash
    │   │   └── InsufficientStockException.java  # Shares unavailable for sale
    │   ├── models/
    │   │   ├── Account.java                     # debit(), credit()
    │   │   ├── Order.java                       # cancel(), addFilledQuantity()
    │   │   ├── OrderBook.java                   # addBuyOrder(), addSellOrder()
    │   │   ├── Stock.java                       # addObserver(), removeObserver()
    │   │   ├── Trade.java                       # tradeId, buyer, seller, stock
    │   │   └── User.java                        # update(), orderStatusUpdate()
    │   ├── observer/
    │   │   └── StockObserver.java               # update()
    │   ├── states/
    │   │   ├── CancelledState.java              # OrderState · cancel()
    │   │   ├── FailedState.java                 # OrderState · cancel()
    │   │   ├── FilledState.java                 # OrderState · cancel()
    │   │   ├── OpenState.java                   # OrderState · cancel()
    │   │   ├── OrderState.java                  # cancel()
    │   │   └── PartiallyFilledState.java        # OrderState · cancel()
    │   ├── strategy/
    │   │   ├── ExecutionStrategy.java           # canExecute()
    │   │   ├── LimitOrderStrategy.java          # ExecutionStrategy · canExecute()
    │   │   └── MarketOrderStrategy.java         # ExecutionStrategy · canExecute()
    │   ├── StockBrokerageSystem.java            # registerUser(), addStock()
    │   ├── StockBrokerageSystemDemo.java        # Run the course scenarios
    │   └── StockExchange.java                   # placeBuyOrder(), placeSellOrder()
    └── test/java/com/systemdesign/lld/stockexchange/
        └── OrderBookTest.java                   # Debit limits and holdings
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `builder` | [OrderBuilder.java](./src/main/java/com/systemdesign/lld/stockexchange/builder/OrderBuilder.java) |
| `enums` | [OrderStatus.java](./src/main/java/com/systemdesign/lld/stockexchange/enums/OrderStatus.java) · [OrderType.java](./src/main/java/com/systemdesign/lld/stockexchange/enums/OrderType.java) · [TransactionType.java](./src/main/java/com/systemdesign/lld/stockexchange/enums/TransactionType.java) |
| `exceptions` | [InsufficientFundsException.java](./src/main/java/com/systemdesign/lld/stockexchange/exceptions/InsufficientFundsException.java) · [InsufficientStockException.java](./src/main/java/com/systemdesign/lld/stockexchange/exceptions/InsufficientStockException.java) |
| `models` | [Account.java](./src/main/java/com/systemdesign/lld/stockexchange/models/Account.java) · [Order.java](./src/main/java/com/systemdesign/lld/stockexchange/models/Order.java) · [OrderBook.java](./src/main/java/com/systemdesign/lld/stockexchange/models/OrderBook.java) · [Stock.java](./src/main/java/com/systemdesign/lld/stockexchange/models/Stock.java) · [Trade.java](./src/main/java/com/systemdesign/lld/stockexchange/models/Trade.java) · [User.java](./src/main/java/com/systemdesign/lld/stockexchange/models/User.java) |
| `observer` | [StockObserver.java](./src/main/java/com/systemdesign/lld/stockexchange/observer/StockObserver.java) |
| `states` | [CancelledState.java](./src/main/java/com/systemdesign/lld/stockexchange/states/CancelledState.java) · [FailedState.java](./src/main/java/com/systemdesign/lld/stockexchange/states/FailedState.java) · [FilledState.java](./src/main/java/com/systemdesign/lld/stockexchange/states/FilledState.java) · [OpenState.java](./src/main/java/com/systemdesign/lld/stockexchange/states/OpenState.java) · [OrderState.java](./src/main/java/com/systemdesign/lld/stockexchange/states/OrderState.java) · [PartiallyFilledState.java](./src/main/java/com/systemdesign/lld/stockexchange/states/PartiallyFilledState.java) |
| `strategy` | [ExecutionStrategy.java](./src/main/java/com/systemdesign/lld/stockexchange/strategy/ExecutionStrategy.java) · [LimitOrderStrategy.java](./src/main/java/com/systemdesign/lld/stockexchange/strategy/LimitOrderStrategy.java) · [MarketOrderStrategy.java](./src/main/java/com/systemdesign/lld/stockexchange/strategy/MarketOrderStrategy.java) |
| Main | [StockBrokerageSystem.java](./src/main/java/com/systemdesign/lld/stockexchange/StockBrokerageSystem.java) · [StockBrokerageSystemDemo.java](./src/main/java/com/systemdesign/lld/stockexchange/StockBrokerageSystemDemo.java) · [StockExchange.java](./src/main/java/com/systemdesign/lld/stockexchange/StockExchange.java) |
| Local test | [OrderBookTest.java](./src/test/java/com/systemdesign/lld/stockexchange/OrderBookTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-online-stock-exchange#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-online-stock-exchange#5-run-and-test)

From this folder, run the local check for **debit limits and holdings** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.stockexchange.OrderBookTest
java -cp "$classes" com.systemdesign.lld.stockexchange.StockBrokerageSystemDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Debit limits and holdings

--- Initial State ---
Member: Alice, Cash: $20000.00, Portfolio: {}
Member: Bob, Cash: $25000.00, Portfolio: {AAPL=50}

--- Trading Simulation Starts ---

--- SCENARIO 1: Alice places a limit buy, Bob places a limit sell that matches ---
Placing BUY order 19322d48-ba63-4b2b-8c1b-9c548e401af9 for 10 shares of AAPL.
Placing SELL order 7faac514-ca63-4bda-b77d-0a708ca25e02 for 20 shares of AAPL.
--- Executing Trade for AAPL at $150.50 ---
[Order Notification for Alice] Order 19322d48-ba63-4b2b-8c1b-9c548e401af9 for AAPL is now FILLED.
[Order Notification for Bob] Order 7faac514-ca63-4bda-b77d-0a708ca25e02 for AAPL is now PARTIALLY_FILLED.
[Notification for Alice] Stock AAPL price updated to: $150.50
[Notification for Bob] Stock AAPL price updated to: $150.50
--- Trade Complete ---

--- Account Status After Trade 1 ---
Member: Alice, Cash: $18495.00, Portfolio: {AAPL=10}
Member: Bob, Cash: $26505.00, Portfolio: {AAPL=40}
Executed trades: 1

--- SCENARIO 2: Market price of GOOG changes ---
[Notification for Alice] Stock GOOG price updated to: $2850.00

--- SCENARIO 3: Alice places an order and then cancels it ---
Placing BUY order 12337355-0697-4ead-ac37-007a12e0af6f for 5 shares of GOOG.
Order status before cancellation: OPEN
[Order Notification for Alice] Order 12337355-0697-4ead-ac37-007a12e0af6f for GOOG is now CANCELLED.
Order 12337355-0697-4ead-ac37-007a12e0af6f has been cancelled.
Order status after cancellation attempt: CANCELLED

--- Bob's sell order was only partially matched ---
Bob's sell order status: PARTIALLY_FILLED

--- Trying to cancel an already FILLED order (State Pattern) ---
Alice's buy order status: FILLED
Cannot cancel a filled order.
Alice's buy order status after cancel attempt: FILLED
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-online-stock-exchange#6-concurrency-and-thread-safety)

Account methods serialize debits and holding changes. Matching must also prevent two incoming orders from filling the same remaining quantity in the book.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
public synchronized void debit(double amount) {

    if (balance < amount) {
        throw new InsufficientFundsException("Insufficient funds to debit " + amount);
    }
    balance -= amount;
}
```

```java
public synchronized void removeStock(String symbol, int quantity) {

    int currentQuantity = portfolio.getOrDefault(symbol, 0);
    if (currentQuantity < quantity) {
        throw new InsufficientStockException("Not enough " + symbol + " stock to sell.");
    }
    portfolio.put(symbol, currentQuantity - quantity);
}
```

```java
class StockExchange {

    public void cancelOrder(Order order) {
        synchronized (this) {
            order.cancel();
            if (order.getStatus() == OrderStatus.CANCELLED) {
                getOrderBook(order.getStock().getSymbol()).removeOrder(order);
            }
        }
    }
}
```

```java
public class Stock {

    private final List<StockObserver> observers = new CopyOnWriteArrayList<>();

    public void setPrice(double newPrice) {
        if (this.price != newPrice) {
            this.price = newPrice;
            notifyObservers();
        }
    }

    private void notifyObservers() {
        for (StockObserver observer : observers) {
            observer.update(this);
        }
    }
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-online-stock-exchange#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Stop-Loss and Stop-Limit Orders</summary>

```java
class StopState implements OrderState, StockObserver {
    private final double triggerPrice;

    public StopState(double triggerPrice) {
        this.triggerPrice = triggerPrice;
    }

    @Override
    public void update(Stock stock) {

        if (stock.getPrice() <= triggerPrice) {

        }
    }

    @Override
    public void cancel(Order order) {
        order.setStatus(OrderStatus.CANCELLED);
        order.setState(new CancelledState());
    }
}
```

</details>

<details>
<summary>Realized Profit and Loss</summary>

```java
class PositionAnalytics {
    private final Map<String, Double> totalCost = new ConcurrentHashMap<>();
    private final Map<String, Integer> totalShares = new ConcurrentHashMap<>();

    public synchronized void recordBuy(String symbol, int qty, double price) {
        totalCost.merge(symbol, qty * price, Double::sum);
        totalShares.merge(symbol, qty, Integer::sum);
    }

    public synchronized double realizedPnl(String symbol, int qty, double salePrice) {
        double avgCost = totalCost.get(symbol) / totalShares.get(symbol);
        return (salePrice - avgCost) * qty;
    }
}
```

</details>

<details>
<summary>Watchlists and Price Alerts</summary>

```java
class PriceAlert implements StockObserver {
    private final double targetPrice;
    private final User user;
    private boolean triggered = false;

    public PriceAlert(double targetPrice, User user) {
        this.targetPrice = targetPrice;
        this.user = user;
    }

    @Override
    public synchronized void update(Stock stock) {
        if (!triggered && stock.getPrice() >= targetPrice) {
            triggered = true;
            System.out.printf("Alert for %s: %s crossed $%.2f%n",
                user.getName(), stock.getSymbol(), targetPrice);
        }
    }
}
```

</details>
