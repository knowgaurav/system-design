# Design Inventory Management System

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Stock holds, fulfillment

Receive stock, reserve units by SKU and ship or release each reservation exactly once.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class InventoryDemo {
        +main()
    }
    class InventoryManagementSystem {
        +count()
        +receive()
        +remove()
        +transfer()
    }
    class Warehouse {
        +receive()
        +available()
        +reserve()
        +cancel()
    }
    class LowStockAlertObserver {
        +reorder()
        +next()
    }
    class Sourcing
    class StockMovement {
        +type()
    }
    class ThresholdRestockStrategy {
        +needed()
    }
    class InventoryObserver
    InventoryDemo ..> InventoryManagementSystem
    InventoryDemo ..> LowStockAlertObserver
    InventoryDemo ..> Sourcing
    InventoryManagementSystem ..> Warehouse
    InventoryManagementSystem ..> Sourcing
    InventoryManagementSystem ..> StockMovement
    InventoryManagementSystem ..> ThresholdRestockStrategy
    InventoryManagementSystem ..> InventoryObserver
    LowStockAlertObserver ..> StockMovement
    LowStockAlertObserver ..|> InventoryObserver
    InventoryObserver ..> StockMovement
```

### Rules and scope

Available quantity equals physical stock minus open holds. Shipping reduces both by the same amount, while cancellation only releases the hold.

## Complexity and Trade-offs

Hash maps give expected O(1) updates. Low-stock reports scan the catalog and sort matching SKUs. Abandoned holds need explicit cancellation.

## Extensions

Supplier replenishment requests, warehouse selection, transfers and stock history.

A transfer searches eligible warehouses in O(W). The event log records both sides. Reorders await an explicit receipt to avoid treating incoming goods as saleable.

## Concurrency and Thread Safety

One network monitor covers source selection, target capacity validation and both inventory updates. A pending reorder is unique per warehouse and SKU.

## Test Coverage

- **Behavior**  [`reserveAndShip`](./src/test/java/com/systemdesign/lld/inventory/InventoryTest.java), [`release`](./src/test/java/com/systemdesign/lld/inventory/InventoryTest.java), [`independentReservations`](./src/test/java/com/systemdesign/lld/inventory/InventoryTest.java), [`sourcing`](./src/test/java/com/systemdesign/lld/inventory/InventoryTest.java), [`failedTransfer`](./src/test/java/com/systemdesign/lld/inventory/InventoryTest.java), [`productMovement`](./src/test/java/com/systemdesign/lld/inventory/InventoryTest.java)
- **Concurrency**  [`competingTransfers`](./src/main/java/com/systemdesign/lld/inventory/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`InventoryDemo.java`](./src/main/java/com/systemdesign/lld/inventory/InventoryDemo.java)
- [`InventoryManagementSystem.java`](./src/main/java/com/systemdesign/lld/inventory/InventoryManagementSystem.java)
- [`Warehouse.java`](./src/main/java/com/systemdesign/lld/inventory/Warehouse.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/inventory/concurrency/ConcurrencyDemo.java)

**enums**

- [`Category.java`](./src/main/java/com/systemdesign/lld/inventory/enums/Category.java)
- [`MovementType.java`](./src/main/java/com/systemdesign/lld/inventory/enums/MovementType.java)

**exceptions**

- [`InventoryException.java`](./src/main/java/com/systemdesign/lld/inventory/exceptions/InventoryException.java)

**extensions**

- [`Reservation.java`](./src/main/java/com/systemdesign/lld/inventory/extensions/Reservation.java)
- [`Sourcing.java`](./src/main/java/com/systemdesign/lld/inventory/extensions/Sourcing.java)

**models**

- [`Product.java`](./src/main/java/com/systemdesign/lld/inventory/models/Product.java)
- [`StockMovement.java`](./src/main/java/com/systemdesign/lld/inventory/models/StockMovement.java)

**observers**

- [`InventoryObserver.java`](./src/main/java/com/systemdesign/lld/inventory/observers/InventoryObserver.java)
- [`LowStockAlertObserver.java`](./src/main/java/com/systemdesign/lld/inventory/observers/LowStockAlertObserver.java)

**strategies**

- [`RestockStrategy.java`](./src/main/java/com/systemdesign/lld/inventory/strategies/RestockStrategy.java)
- [`ThresholdRestockStrategy.java`](./src/main/java/com/systemdesign/lld/inventory/strategies/ThresholdRestockStrategy.java)

**tests**

- [`InventoryTest.java`](./src/test/java/com/systemdesign/lld/inventory/InventoryTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.inventory.InventoryTest
java -cp out com.systemdesign.lld.inventory.InventoryDemo
java -cp out com.systemdesign.lld.inventory.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] reserveAndShip
  [PASS] release
  [PASS] independentReservations
  [PASS] sourcing
  [PASS] failedTransfer
  [PASS] competingTransfers
  [PASS] productMovement
Results: 7 passed, 0 failed
[StockMovement[site=North, sku=pen, delta=7, reason=receipt], StockMovement[site=North, sku=pen, delta=-4, reason=issue], StockMovement[site=West, sku=pen, delta=4, reason=receipt], StockMovement[site=North, sku=pen, delta=0, reason=transfer to West]]
[StockMovement[site=North, sku=pen, delta=20, reason=supplier]]
Optional[StockMovement[site=North, sku=pen, delta=20, reason=supplier]]
Verified competingTransfers
```
