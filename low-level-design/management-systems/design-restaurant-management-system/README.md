# Design Restaurant Management System

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Order item State`, `Observer`, `Bill Decorator`

`RestaurantManagementSystemFacade` coordinates seating, orders and billing. Each `OrderItem` progresses independently. `BillDecorator` layers tax and service charges over the base amount.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-restaurant-management-system#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  A soup is ready while the main course is still cooking. The waiter can serve the soup, but the table still has unfinished work.

**Trace the demo** · [RestaurantManagementSystemDemo](./src/main/java/com/systemdesign/lld/restaurant/RestaurantManagementSystemDemo.java)

Order items drive kitchen updates. At billing, the 8% tax and service charge produce a total of 23.90 and table one becomes available again.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why give each dish a state?** | A single status for the entire order cannot distinguish a served starter from a main course still in preparation. |
| **Why can decorator order matter?** | A percentage applied after another charge uses a different subtotal. Decide which fees are taxable before wrapping the bill. |
| **How do you avoid seating two groups at one table?** | Check the table’s capacity and availability together with recording the assignment. A separate read followed by an unguarded write can double-book it. |
| **Where can a split bill lose money?** | A bill of 100 cents divided among three diners leaves one cent. Assign 34, 33 and 33 after applying discounts and fees so the parts reconcile exactly. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class TableStatus {
        <<enumeration>>
        AVAILABLE
        OCCUPIED
        RESERVED
    }

    class Table {
        -int id
        -int capacity
        -TableStatus status
    }

    class MenuItem {
        -String id
        -String name
        -double price
    }

    class Menu {
        -Map~String, MenuItem~ items
        +addItem(MenuItem item) void
        +getItem(String id) MenuItem
    }

    class Order {
        -int orderId
        -int tableId
        -List~OrderItem~ items
        +addItem(OrderItem item) void
        +getTotalPrice() double
    }

    class OrderItem {
        -MenuItem menuItem
        -Order order
        -int quantity
        -OrderItemState state
        -List~OrderObserver~ observers
        +nextState() void
        +addObserver(OrderObserver observer) void
        +notifyObservers() void
    }

    class Staff {
        <<abstract>>
        #String id
        #String name
    }

    class Chef {
        +prepareOrder(Order order) void
    }

    class Waiter {
        +serveOrder(Order order) void
        +update(OrderItem item) void
    }

    class OrderObserver {
        <<interface>>
        +update(OrderItem item) void
    }

    class OrderItemState {
        <<interface>>
        +next(OrderItem item) void
        +getStatus() String
    }

    class OrderedState

    class PreparingState

    class ReadyForPickupState

    class ServedState

    class BillComponent {
        <<interface>>
        +calculateTotal() double
        +getDescription() String
    }

    class BaseBill {
        -Order order
    }

    class BillDecorator {
        <<abstract>>
        #BillComponent wrapped
    }

    class TaxDecorator {
        -double taxRate
    }

    class ServiceChargeDecorator {
        -double serviceCharge
    }

    class Bill {
        -BillComponent component
        +printBill() void
    }

    class Restaurant {
        -Restaurant INSTANCE
        -Map~String, Waiter~ waiters
        -Map~String, Chef~ chefs
        -Map~Integer, Table~ tables
        -Menu menu
        +getInstance() Restaurant
    }

    class RestaurantManagementSystemFacade {
        -RestaurantManagementSystemFacade instance
        -Restaurant restaurant
        -Map~Integer, Order~ orders
        +getInstance() RestaurantManagementSystemFacade
        +takeOrder(int tableId, String waiterId, List~String~ menuItemIds) Order
        +markItemsAsReady(int orderId) void
        +serveOrder(String waiterId, int orderId) void
        +generateBill(int orderId, double taxRate, double serviceCharge) Bill
    }

    Table --> TableStatus
    Menu o--> MenuItem
    Order *--> OrderItem
    OrderItem --> MenuItem
    OrderItem --> Order
    OrderItem --> OrderItemState
    OrderItem o--> OrderObserver
    Staff <|-- Chef
    Staff <|-- Waiter
    OrderObserver <|.. Waiter
    OrderItemState <|.. OrderedState
    OrderItemState <|.. PreparingState
    OrderItemState <|.. ReadyForPickupState
    OrderItemState <|.. ServedState
    BillComponent <|.. BaseBill
    BillComponent <|.. BillDecorator
    BillDecorator <|-- TaxDecorator
    BillDecorator <|-- ServiceChargeDecorator
    BillDecorator o--> BillComponent
    BaseBill --> Order
    Bill --> BillComponent
    Restaurant *--> Table
    Restaurant *--> Staff
    Restaurant *--> Menu
    RestaurantManagementSystemFacade --> Restaurant
    RestaurantManagementSystemFacade --> Order
    RestaurantManagementSystemFacade ..> Bill
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Find a table | $O(T)$ | $O(1)$ | Inspect up to T tables for capacity and status. |
| Compute a bill | $O(I + D)$ | $O(D)$ | Sum I items and call through D decorators. |

---

## Project Layout

```text
design-restaurant-management-system/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/restaurant/
    │   ├── decorators/
    │   │   ├── BillDecorator.java                 # BillComponent · calculateTotal()
    │   │   ├── ServiceChargeDecorator.java        # BillDecorator · calculateTotal()
    │   │   └── TaxDecorator.java                  # BillDecorator · calculateTotal()
    │   ├── enums/
    │   │   └── TableStatus.java                   # AVAILABLE, OCCUPIED, RESERVED
    │   ├── models/
    │   │   ├── BaseBill.java                      # BillComponent · calculateTotal()
    │   │   ├── Bill.java                          # printBill()
    │   │   ├── BillComponent.java                 # calculateTotal()
    │   │   ├── Chef.java                          # Staff · prepareOrder()
    │   │   ├── Menu.java                          # addItem()
    │   │   ├── MenuItem.java                      # id, name, price
    │   │   ├── Order.java                         # addItem()
    │   │   ├── OrderItem.java                     # nextState(), addObserver()
    │   │   ├── Restaurant.java                    # addWaiter(), addChef()
    │   │   ├── Staff.java                         # id, name
    │   │   ├── Table.java                         # id, capacity, status
    │   │   └── Waiter.java                        # Staff · serveOrder(), update()
    │   ├── observer/
    │   │   └── OrderObserver.java                 # update()
    │   ├── states/
    │   │   ├── OrderedState.java                  # OrderItemState · next()
    │   │   ├── OrderItemState.java                # next()
    │   │   ├── PreparingState.java                # OrderItemState · next()
    │   │   ├── ReadyForPickupState.java           # OrderItemState · next()
    │   │   └── ServedState.java                   # OrderItemState · next()
    │   ├── RestaurantManagementSystemDemo.java    # Run the course scenarios
    │   └── RestaurantManagementSystemFacade.java  # addTable(), addWaiter()
    └── test/java/com/systemdesign/lld/restaurant/
        └── RestaurantTest.java                    # Table occupancy and capacity
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `decorators` | [BillDecorator.java](./src/main/java/com/systemdesign/lld/restaurant/decorators/BillDecorator.java) · [ServiceChargeDecorator.java](./src/main/java/com/systemdesign/lld/restaurant/decorators/ServiceChargeDecorator.java) · [TaxDecorator.java](./src/main/java/com/systemdesign/lld/restaurant/decorators/TaxDecorator.java) |
| `enums` | [TableStatus.java](./src/main/java/com/systemdesign/lld/restaurant/enums/TableStatus.java) |
| `models` | [BaseBill.java](./src/main/java/com/systemdesign/lld/restaurant/models/BaseBill.java) · [Bill.java](./src/main/java/com/systemdesign/lld/restaurant/models/Bill.java) · [BillComponent.java](./src/main/java/com/systemdesign/lld/restaurant/models/BillComponent.java) · [Chef.java](./src/main/java/com/systemdesign/lld/restaurant/models/Chef.java) · [Menu.java](./src/main/java/com/systemdesign/lld/restaurant/models/Menu.java) · [MenuItem.java](./src/main/java/com/systemdesign/lld/restaurant/models/MenuItem.java) · [Order.java](./src/main/java/com/systemdesign/lld/restaurant/models/Order.java) · [OrderItem.java](./src/main/java/com/systemdesign/lld/restaurant/models/OrderItem.java) · [Restaurant.java](./src/main/java/com/systemdesign/lld/restaurant/models/Restaurant.java) · [Staff.java](./src/main/java/com/systemdesign/lld/restaurant/models/Staff.java) · [Table.java](./src/main/java/com/systemdesign/lld/restaurant/models/Table.java) · [Waiter.java](./src/main/java/com/systemdesign/lld/restaurant/models/Waiter.java) |
| `observer` | [OrderObserver.java](./src/main/java/com/systemdesign/lld/restaurant/observer/OrderObserver.java) |
| `states` | [OrderedState.java](./src/main/java/com/systemdesign/lld/restaurant/states/OrderedState.java) · [OrderItemState.java](./src/main/java/com/systemdesign/lld/restaurant/states/OrderItemState.java) · [PreparingState.java](./src/main/java/com/systemdesign/lld/restaurant/states/PreparingState.java) · [ReadyForPickupState.java](./src/main/java/com/systemdesign/lld/restaurant/states/ReadyForPickupState.java) · [ServedState.java](./src/main/java/com/systemdesign/lld/restaurant/states/ServedState.java) |
| Main | [RestaurantManagementSystemDemo.java](./src/main/java/com/systemdesign/lld/restaurant/RestaurantManagementSystemDemo.java) · [RestaurantManagementSystemFacade.java](./src/main/java/com/systemdesign/lld/restaurant/RestaurantManagementSystemFacade.java) |
| Local test | [RestaurantTest.java](./src/test/java/com/systemdesign/lld/restaurant/RestaurantTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-restaurant-management-system#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-restaurant-management-system#5-run-and-test)

From this folder, run the local check for **table occupancy and capacity** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.restaurant.RestaurantTest
java -cp "$classes" com.systemdesign.lld.restaurant.RestaurantManagementSystemDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Table occupancy and capacity

=== Initializing Restaurant System ===
Initialization Complete.

=== SCENARIO 1: Taking an order ===
Table 1 is now OCCUPIED.
Chef Gordon received order 1 and is starting preparation.
Item 'Margherita Pizza' state changed to: PREPARING
Item 'Coke' state changed to: PREPARING
Order taken successfully. Order ID: 1

=== SCENARIO 2: Chef prepares, Waiter gets notified ===

Chef has finished preparing order 1
Item 'Margherita Pizza' state changed to: READY_FOR_PICKUP
>>> WAITER Alice NOTIFIED: Item 'Margherita Pizza' (x1) for table 1 is READY FOR PICKUP.
Item 'Coke' state changed to: READY_FOR_PICKUP
>>> WAITER Alice NOTIFIED: Item 'Coke' (x2) for table 1 is READY FOR PICKUP.
Waiter Alice is serving order 1
Item 'Margherita Pizza' state changed to: SERVED
Item 'Coke' state changed to: SERVED

=== SCENARIO 3: Generating the bill ===
Table 1 is now AVAILABLE.

--- BILL ---
Description: Order Items, Tax @8.0%, Service Charge
Total: $23.90
------------
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-restaurant-management-system#6-concurrency-and-thread-safety)

Atomic counters assign identifiers. Reserving a table and updating an order require separate coordination. Avoid charging for an item while another thread cancels it.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
class Table {
    private TableStatus status;

    public synchronized boolean occupyIfAvailable() {
        if (status != TableStatus.AVAILABLE) {
            return false;
        }
        status = TableStatus.OCCUPIED;
        return true;
    }
}
```

```java
class Order {
    private final List<OrderItem> items = new ArrayList<>();

    public synchronized void addItem(OrderItem item) {
        items.add(item);
    }

    public synchronized double getTotalPrice() {
        return items.stream()
                .mapToDouble(i -> i.getMenuItem().getPrice())
                .sum();
    }
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-restaurant-management-system#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Table Reservations and Pre-Booking</summary>

```java
class Reservation {
    private final int tableId;
    private final String guestName;
    private final LocalDateTime slotStart;
    private final LocalDateTime slotEnd;

    public Reservation(int tableId, String guestName,
                       LocalDateTime slotStart, LocalDateTime slotEnd) {
        this.tableId = tableId;
        this.guestName = guestName;
        this.slotStart = slotStart;
        this.slotEnd = slotEnd;
    }

    public boolean conflictsWith(LocalDateTime now) {
        return !now.isBefore(slotStart) && now.isBefore(slotEnd);
    }

    public int getTableId() { return tableId; }
}
```

</details>

<details>
<summary>Ingredient Inventory and Stock Deduction</summary>

```java
class Inventory {
    private final Map<String, Integer> stock = new HashMap<>();

    public synchronized boolean tryConsume(Map<String, Integer> recipe) {
        for (var e : recipe.entrySet()) {
            if (stock.getOrDefault(e.getKey(), 0) < e.getValue()) {
                return false;
            }
        }
        recipe.forEach((ing, qty) -> stock.merge(ing, -qty, Integer::sum));
        return true;
    }
}
```

</details>

<details>
<summary>Loyalty Discounts and Split Billing</summary>

```java
class LoyaltyDiscountDecorator extends BillDecorator {
    private final double rate;

    public LoyaltyDiscountDecorator(BillComponent component, double rate) {
        super(component);
        this.rate = rate;
    }

    @Override
    public double calculateTotal() {
        return super.calculateTotal() * (1 - rate);
    }

    @Override
    public String getDescription() {
        return super.getDescription() + ", Loyalty Discount";
    }
}

class BillSplitter {
    public static double[] splitEvenly(BillComponent bill, int payers) {
        double share = bill.calculateTotal() / payers;
        double[] shares = new double[payers];
        java.util.Arrays.fill(shares, share);
        return shares;
    }
}
```

</details>
