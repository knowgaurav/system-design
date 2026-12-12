# Design Inventory Management System

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Warehouse inventory`, `Stock movements`, `Restock Strategy`

`Warehouse` stores quantities by product ID and records each `StockMovement`. `InventoryManagementSystem` coordinates transfers between warehouses. `RestockStrategy` decides when stock warrants replenishment.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-inventory-management-system#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  Move four units from a warehouse holding ten to another holding two. The final counts must be six and six. A transfer cannot create or destroy units.

**Trace the demo** · [InventoryDemo](./src/main/java/com/systemdesign/lld/inventory/InventoryDemo.java)

Removing 45 of 50 laptops triggers a low-stock alert. Moving 20 units from the second warehouse leaves 25 and 10. The transfer preserves all 35 remaining units.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **What is the difference between Product and inventory?** | `Product` identifies the item. Each warehouse owns its own quantity for that product ID. |
| **How do you prevent an incomplete transfer?** | Validate the source count and update both warehouses as a unit. If locking warehouses individually, acquire them in a consistent order for opposing transfers. |
| **Why record movements as well as balances?** | Current quantities answer availability questions quickly. Movements explain when and why quantities changed and support an audit by product. |
| **Does a reorder immediately increase stock?** | A supplier request records intent. Only a receipt adds usable units. Track outstanding requests so repeated low-stock checks do not order the same batch again. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class Category {
        <<enumeration>>
        ELECTRONICS
        CLOTHING
        FOOD
        FURNITURE
    }

    class MovementType {
        <<enumeration>>
        ADDITION
        REMOVAL
        TRANSFER
    }

    class InventoryException {
        -String message
    }

    class Product {
        -String id
        -String name
        -Category category
        -double price
    }

    class StockMovement {
        -Product product
        -MovementType type
        -int quantity
        -String sourceWarehouse
        -String destinationWarehouse
        -datetime timestamp
    }

    class RestockStrategy {
        <<interface>>
        +shouldRestock(String productId, int currentQuantity) boolean
        +getRestockQuantity(String productId) int
    }

    class InventoryObserver {
        <<interface>>
        +onStockUpdated(String warehouseId, String productId, int newQuantity)
        +onStockMovement(StockMovement movement)
    }

    class ThresholdRestockStrategy {
        -int reorderLevel
        -int restockQuantity
        +shouldRestock(String productId, int currentQuantity) boolean
        +getRestockQuantity(String productId) int
    }

    class LowStockAlertObserver {
        -int threshold
        +onStockUpdated(String warehouseId, String productId, int newQuantity)
        +onStockMovement(StockMovement movement)
    }

    class Warehouse {
        -String id
        -String name
        -Map~String, int~ inventory
        -Map~String, Product~ products
        -List~StockMovement~ movements
        -RestockStrategy restockStrategy
        +setRestockStrategy(RestockStrategy strategy)
        +addProduct(Product product)
        +addStock(String productId, int quantity) StockMovement
        +removeStock(String productId, int quantity) StockMovement
        +decreaseForTransfer(String productId, int quantity)
        +increaseForTransfer(String productId, int quantity)
        +recordMovement(StockMovement movement)
    }

    class InventoryManagementSystem {
        -InventoryManagementSystem instance
        -Map~String, Warehouse~ warehouses
        -List~InventoryObserver~ observers
        +getInstance() InventoryManagementSystem
        +addWarehouse(Warehouse warehouse)
        +addStock(String warehouseId, String productId, int quantity)
        +removeStock(String warehouseId, String productId, int quantity)
        +transferStock(String fromId, String toId, String productId, int quantity)
        +addObserver(InventoryObserver observer)
    }

    Product --> Category : has
    StockMovement --> MovementType : classifies
    StockMovement --> Product : records
    RestockStrategy <|.. ThresholdRestockStrategy
    InventoryObserver <|.. LowStockAlertObserver
    Warehouse *-- Product : stores
    Warehouse *-- StockMovement : records
    Warehouse --> RestockStrategy : uses
    Warehouse ..> InventoryException : throws
    InventoryManagementSystem o-- Warehouse : manages
    InventoryManagementSystem --> InventoryObserver : notifies
    InventoryManagementSystem ..> InventoryException : throws
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Read a quantity | $O(1)$ | $O(1)$ | Expected lookup by product ID. |
| Filter movement history | $O(M)$ | $O(K)$ | Scan M records and keep K matches. |

---

## Project Layout

```text
design-inventory-management-system/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/inventory/
    │   ├── enums/
    │   │   ├── Category.java                  # ELECTRONICS, CLOTHING, FOOD, FURNITURE
    │   │   └── MovementType.java              # ADDITION, REMOVAL, TRANSFER
    │   ├── exceptions/
    │   │   └── InventoryException.java        # Invalid stock operation
    │   ├── models/
    │   │   ├── Product.java                   # id, name, category, price
    │   │   └── StockMovement.java             # product, type, quantity, sourceWarehouse
    │   ├── observers/
    │   │   ├── InventoryObserver.java         # onStockUpdated(), onStockMovement()
    │   │   └── LowStockAlertObserver.java     # onStockUpdated(), onStockMovement()
    │   ├── strategies/
    │   │   ├── RestockStrategy.java           # shouldRestock()
    │   │   └── ThresholdRestockStrategy.java  # RestockStrategy · shouldRestock()
    │   ├── InventoryDemo.java                 # Run the course scenarios
    │   ├── InventoryManagementSystem.java     # addWarehouse(), addStock()
    │   └── Warehouse.java                     # addProduct(), addStock()
    └── test/java/com/systemdesign/lld/inventory/
        └── InventoryTest.java                 # Stock removal and overdraft rejection
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `enums` | [Category.java](./src/main/java/com/systemdesign/lld/inventory/enums/Category.java) · [MovementType.java](./src/main/java/com/systemdesign/lld/inventory/enums/MovementType.java) |
| `exceptions` | [InventoryException.java](./src/main/java/com/systemdesign/lld/inventory/exceptions/InventoryException.java) |
| `models` | [Product.java](./src/main/java/com/systemdesign/lld/inventory/models/Product.java) · [StockMovement.java](./src/main/java/com/systemdesign/lld/inventory/models/StockMovement.java) |
| `observers` | [InventoryObserver.java](./src/main/java/com/systemdesign/lld/inventory/observers/InventoryObserver.java) · [LowStockAlertObserver.java](./src/main/java/com/systemdesign/lld/inventory/observers/LowStockAlertObserver.java) |
| `strategies` | [RestockStrategy.java](./src/main/java/com/systemdesign/lld/inventory/strategies/RestockStrategy.java) · [ThresholdRestockStrategy.java](./src/main/java/com/systemdesign/lld/inventory/strategies/ThresholdRestockStrategy.java) |
| Main | [InventoryDemo.java](./src/main/java/com/systemdesign/lld/inventory/InventoryDemo.java) · [InventoryManagementSystem.java](./src/main/java/com/systemdesign/lld/inventory/InventoryManagementSystem.java) · [Warehouse.java](./src/main/java/com/systemdesign/lld/inventory/Warehouse.java) |
| Local test | [InventoryTest.java](./src/test/java/com/systemdesign/lld/inventory/InventoryTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-inventory-management-system#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-inventory-management-system#5-run-and-test)

From this folder, run the local check for **stock removal and overdraft rejection** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.inventory.InventoryTest
java -cp "$classes" com.systemdesign.lld.inventory.InventoryDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Stock removal and overdraft rejection

========== SCENARIO 1: ADD STOCK ==========
[MOVEMENT] ADDITION: 50x Laptop at Main Warehouse
[MOVEMENT] ADDITION: 200x T-Shirt at Main Warehouse
[MOVEMENT] ADDITION: 100x Rice Bag at Main Warehouse
[MOVEMENT] ADDITION: 30x Laptop at East Warehouse
[MOVEMENT] ADDITION: 75x Rice Bag at East Warehouse

W1 Laptop stock: 50
W2 Laptop stock: 30

========== SCENARIO 2: REMOVE STOCK ==========
[LOW STOCK ALERT] P1 in warehouse W1: only 5 units remaining
[MOVEMENT] REMOVAL: 45x Laptop at Main Warehouse
[RESTOCK SUGGESTION] P1 in W1 needs restocking. Order quantity: 50
W1 Laptop stock after removal: 5

========== SCENARIO 3: TRANSFER STOCK ==========
[MOVEMENT] TRANSFER: 20x Laptop at Main Warehouse
W1 Laptop stock after transfer: 25
W2 Laptop stock after transfer: 10

========== SCENARIO 4: ERROR HANDLING ==========
Error: Insufficient stock for Laptop in East Warehouse. Available: 10, Requested: 100

========== MOVEMENT HISTORY (W1) ==========
[2026-12-28 13:04:40] ADDITION: 50x Laptop -> Main Warehouse
[2026-12-28 13:04:40] ADDITION: 200x T-Shirt -> Main Warehouse
[2026-12-28 13:04:40] ADDITION: 100x Rice Bag -> Main Warehouse
[2026-12-28 13:04:40] REMOVAL: 45x Laptop <- Main Warehouse
[2026-12-28 13:04:40] TRANSFER: 20x Laptop from East Warehouse to Main Warehouse
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-inventory-management-system#6-concurrency-and-thread-safety)

A warehouse serializes stock changes. The available quantity and movement record must describe the same transaction. A transfer also touches the destination warehouse.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
public synchronized void removeStock(String productId, int quantity) {
    validateProductExists(productId);
    if (quantity <= 0) {
        throw new InventoryException("Quantity must be positive");
    }
    int currentStock = inventory.getOrDefault(productId, 0);
    if (currentStock < quantity) {
        throw new InventoryException("Insufficient stock for " + productId);
    }

    inventory.put(productId, currentStock - quantity);
    movements.add(new StockMovement(products.get(productId),
        MovementType.REMOVAL, quantity, name, null));
}
```

```java
public synchronized void transferStock(String fromWarehouseId, String toWarehouseId,
                                       String productId, int quantity) {
    Warehouse from = getWarehouseOrThrow(fromWarehouseId);
    Warehouse to = getWarehouseOrThrow(toWarehouseId);

    from.decreaseForTransfer(productId, quantity);
    try {
        to.increaseForTransfer(productId, quantity);
    } catch (RuntimeException e) {
        from.increaseForTransfer(productId, quantity);
        throw e;
    }

    StockMovement transfer = new StockMovement(from.getProduct(productId),
        MovementType.TRANSFER, quantity, from.getName(), to.getName());
    from.recordMovement(transfer);
    to.recordMovement(transfer);
    notifyStockMovement(transfer);
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-inventory-management-system#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Automatic Supplier Reorder</summary>

```java
class AutoReorderObserver implements InventoryObserver {
    private final RestockStrategy strategy;
    private final SupplierClient supplier;

    public AutoReorderObserver(RestockStrategy strategy, SupplierClient supplier) {
        this.strategy = strategy;
        this.supplier = supplier;
    }

    @Override
    public void onStockUpdated(String warehouseId, String productId, int newQuantity) {
        if (strategy.shouldRestock(productId, newQuantity)) {
            int qty = strategy.getRestockQuantity(productId);
            supplier.placeOrder(warehouseId, productId, qty);
        }
    }

    @Override
    public void onStockMovement(StockMovement movement) {   }
}
```

</details>

<details>
<summary>Multi-Warehouse Transfer Optimization</summary>

```java
class NearestSurplusStrategy implements TransferSourceStrategy {
    @Override
    public Warehouse pickSource(List<Warehouse> candidates, String productId,
                                int needed, Warehouse target) {
        return candidates.stream()
            .filter(w -> w != target && w.getStock(productId) >= needed)
            .min(Comparator.comparingInt(w -> distanceBetween(target, w)))
            .orElse(null);
    }
}
```

</details>

<details>
<summary>Audit Log and History Query</summary>

```java
class AuditLog {
    public List<StockMovement> query(List<Warehouse> warehouses, String productId,
                                     MovementType type, LocalDateTime from, LocalDateTime to) {
        return warehouses.stream()
            .flatMap(w -> w.getMovements().stream())
            .filter(m -> m.getProduct().getId().equals(productId))
            .filter(m -> m.getType() == type)
            .filter(m -> !m.getTimestamp().isBefore(from) && !m.getTimestamp().isAfter(to))
            .collect(Collectors.toList());
    }
}
```

</details>
