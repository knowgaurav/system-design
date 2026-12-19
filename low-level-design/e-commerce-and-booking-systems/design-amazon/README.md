# Design Amazon

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Atomic checkout, order lifecycle

List products, search in-stock SKUs and check out a basket against shared inventory.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class OnlineShoppingDemo {
        +main()
    }
    class OnlineShoppingSystem {
        +list()
        +search()
        +checkout()
        +update()
    }
    class Order {
        +orderStatus()
        +state()
    }
    class ShoppingCart {
        +add()
        +save()
        +pay()
    }
    class PaymentService {
        +pay()
    }
    class OrderService {
        +ship()
        +deliver()
    }
    class InventoryService {
        +stock()
    }
    class PlacedState {
        +name()
        +allows()
    }
    OnlineShoppingDemo ..> OnlineShoppingSystem
    OnlineShoppingSystem ..> Order
    Order ..> PlacedState
    ShoppingCart ..> OnlineShoppingSystem
    ShoppingCart ..> Order
    PaymentService ..> OnlineShoppingSystem
    PaymentService ..> Order
    PaymentService ..> ShoppingCart
    OrderService ..> OnlineShoppingSystem
    OrderService ..> Order
    InventoryService ..> OnlineShoppingSystem
```

### Rules and scope

Validate the entire basket before deducting any stock. Cancellation restores stock once and is allowed only before shipment. Order history retains the original total.

## Complexity and Trade-offs

Serializing checkout prevents overselling in one instance. A basket of K items uses O(K log N) time against N sorted prices. History scans all orders.

## Extensions

Verified reviews, ratings, saved items, category recommendations, gift wrapping and payment rollback.

Suggestions prioritize reviewed items in previously purchased categories. Wrapping charges once per order. Payment adapters are synchronous in this simulation.

## Concurrency and Thread Safety

Checkout reserves inventory before charging. A rejected payment restores the stock. Per-customer shopping cart snapshots prevent concurrent edits from being lost.

## Test Coverage

- **Behavior**  [`checkoutAndCancellation`](./src/test/java/com/systemdesign/lld/amazon/MarketplaceTest.java), [`shipping`](./src/test/java/com/systemdesign/lld/amazon/MarketplaceTest.java), [`historyOwnership`](./src/test/java/com/systemdesign/lld/amazon/MarketplaceTest.java), [`reviewAndGift`](./src/test/java/com/systemdesign/lld/amazon/MarketplaceTest.java), [`restoreStock`](./src/test/java/com/systemdesign/lld/amazon/MarketplaceTest.java), [`fulfillment`](./src/test/java/com/systemdesign/lld/amazon/MarketplaceTest.java)
- **Concurrency**  [`lastUnit`](./src/main/java/com/systemdesign/lld/amazon/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`OnlineShoppingDemo.java`](./src/main/java/com/systemdesign/lld/amazon/OnlineShoppingDemo.java)
- [`OnlineShoppingSystem.java`](./src/main/java/com/systemdesign/lld/amazon/OnlineShoppingSystem.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/amazon/concurrency/ConcurrencyDemo.java)

**enums**

- [`OrderStatus.java`](./src/main/java/com/systemdesign/lld/amazon/enums/OrderStatus.java)
- [`ProductCategory.java`](./src/main/java/com/systemdesign/lld/amazon/enums/ProductCategory.java)

**exceptions**

- [`OutOfStockException.java`](./src/main/java/com/systemdesign/lld/amazon/exceptions/OutOfStockException.java)

**models**

- [`Account.java`](./src/main/java/com/systemdesign/lld/amazon/models/Account.java)
- [`Address.java`](./src/main/java/com/systemdesign/lld/amazon/models/Address.java)
- [`CartItem.java`](./src/main/java/com/systemdesign/lld/amazon/models/CartItem.java)
- [`Customer.java`](./src/main/java/com/systemdesign/lld/amazon/models/Customer.java)
- [`Order.java`](./src/main/java/com/systemdesign/lld/amazon/models/Order.java)
- [`OrderLineItem.java`](./src/main/java/com/systemdesign/lld/amazon/models/OrderLineItem.java)
- [`Product.java`](./src/main/java/com/systemdesign/lld/amazon/models/Product.java)
- [`ShoppingCart.java`](./src/main/java/com/systemdesign/lld/amazon/models/ShoppingCart.java)

**observers**

- [`OrderObserver.java`](./src/main/java/com/systemdesign/lld/amazon/observers/OrderObserver.java)
- [`Subject.java`](./src/main/java/com/systemdesign/lld/amazon/observers/Subject.java)

**services**

- [`InventoryService.java`](./src/main/java/com/systemdesign/lld/amazon/services/InventoryService.java)
- [`OrderService.java`](./src/main/java/com/systemdesign/lld/amazon/services/OrderService.java)
- [`PaymentService.java`](./src/main/java/com/systemdesign/lld/amazon/services/PaymentService.java)
- [`SearchService.java`](./src/main/java/com/systemdesign/lld/amazon/services/SearchService.java)

**states**

- [`CancelledState.java`](./src/main/java/com/systemdesign/lld/amazon/states/CancelledState.java)
- [`DeliveredState.java`](./src/main/java/com/systemdesign/lld/amazon/states/DeliveredState.java)
- [`OrderState.java`](./src/main/java/com/systemdesign/lld/amazon/states/OrderState.java)
- [`PlacedState.java`](./src/main/java/com/systemdesign/lld/amazon/states/PlacedState.java)
- [`ShippedState.java`](./src/main/java/com/systemdesign/lld/amazon/states/ShippedState.java)

**strategies**

- [`CreditCardPaymentStrategy.java`](./src/main/java/com/systemdesign/lld/amazon/strategies/CreditCardPaymentStrategy.java)
- [`PaymentStrategy.java`](./src/main/java/com/systemdesign/lld/amazon/strategies/PaymentStrategy.java)
- [`UPIPaymentStrategy.java`](./src/main/java/com/systemdesign/lld/amazon/strategies/UPIPaymentStrategy.java)

**tests**

- [`MarketplaceTest.java`](./src/test/java/com/systemdesign/lld/amazon/MarketplaceTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.amazon.MarketplaceTest
java -cp out com.systemdesign.lld.amazon.OnlineShoppingDemo
java -cp out com.systemdesign.lld.amazon.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] checkoutAndCancellation
  [PASS] shipping
  [PASS] historyOwnership
  [PASS] reviewAndGift
  [PASS] restoreStock
  [PASS] lastUnit
  [PASS] fulfillment
Results: 7 passed, 0 failed
Order[id=1, buyer=A, items={pen=1}, total=230, status=PLACED]
[pencil]
Verified lastUnit
```
