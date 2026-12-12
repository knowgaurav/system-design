# Design Restaurant Management System

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Table allocation, FIFO orders

Seat guests at the smallest free table that fits, serve dishes in order and close the bill.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class RestaurantManagementSystemDemo {
        +main()
    }
    class OrderItem {
        +dish()
        +state()
        +observe()
        +advance()
    }
    class RestaurantManagementSystemFacade {
        +book()
        +arrive()
        +menu()
        +supply()
    }
    class Chef {
        +prepare()
        +ready()
    }
    class Waiter {
        +serve()
    }
    class Restaurant {
        +seat()
        +seatAt()
        +order()
        +serve()
    }
    class Order {
        +bill()
    }
    class BaseBill {
        +total()
    }
    RestaurantManagementSystemDemo ..> OrderItem
    RestaurantManagementSystemDemo ..> RestaurantManagementSystemFacade
    RestaurantManagementSystemDemo ..> Chef
    RestaurantManagementSystemDemo ..> Waiter
    RestaurantManagementSystemDemo ..> Order
    RestaurantManagementSystemDemo ..> BaseBill
    RestaurantManagementSystemFacade ..> Restaurant
    Chef ..> OrderItem
    Waiter ..> OrderItem
    Order ..> OrderItem
```

### Rules and scope

A party holds its table until checkout. Pending kitchen items block checkout. The bill snapshots the served dishes and totals their prices.

## Complexity and Trade-offs

Seating scans T tables in O(T) time. Enqueuing and serving cost amortized O(1). One kitchen queue per table preserves local order but leaves coordination across tables to the caller.

## Extensions

Advance table bookings, recipe inventory, loyalty pricing and bill splitting.

Intervals are half-open. Bills split in cents and distribute the remainder in seat order. Booking scans the calendar and table list.

## Concurrency and Thread Safety

The dining room checks overlapping bookings and occupies the chosen table under one lock. Ingredient checks finish before a dish reaches the kitchen.

## Test Coverage

- **Behavior**  [`serviceAndBill`](./src/test/java/com/systemdesign/lld/restaurant/RestaurantTest.java), [`noDoubleSeating`](./src/test/java/com/systemdesign/lld/restaurant/RestaurantTest.java), [`kitchenOrder`](./src/test/java/com/systemdesign/lld/restaurant/RestaurantTest.java), [`calendar`](./src/test/java/com/systemdesign/lld/restaurant/RestaurantTest.java), [`inventoryAndBill`](./src/test/java/com/systemdesign/lld/restaurant/RestaurantTest.java), [`tableToBill`](./src/test/java/com/systemdesign/lld/restaurant/RestaurantTest.java)
- **Concurrency**  [`competingHosts`](./src/main/java/com/systemdesign/lld/restaurant/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`RestaurantManagementSystemDemo.java`](./src/main/java/com/systemdesign/lld/restaurant/RestaurantManagementSystemDemo.java)
- [`RestaurantManagementSystemFacade.java`](./src/main/java/com/systemdesign/lld/restaurant/RestaurantManagementSystemFacade.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/restaurant/concurrency/ConcurrencyDemo.java)

**decorators**

- [`BillDecorator.java`](./src/main/java/com/systemdesign/lld/restaurant/decorators/BillDecorator.java)
- [`ServiceChargeDecorator.java`](./src/main/java/com/systemdesign/lld/restaurant/decorators/ServiceChargeDecorator.java)
- [`TaxDecorator.java`](./src/main/java/com/systemdesign/lld/restaurant/decorators/TaxDecorator.java)

**enums**

- [`TableStatus.java`](./src/main/java/com/systemdesign/lld/restaurant/enums/TableStatus.java)

**extensions**

- [`Discount.java`](./src/main/java/com/systemdesign/lld/restaurant/extensions/Discount.java)
- [`Dish.java`](./src/main/java/com/systemdesign/lld/restaurant/extensions/Dish.java)
- [`KitchenState.java`](./src/main/java/com/systemdesign/lld/restaurant/extensions/KitchenState.java)

**models**

- [`BaseBill.java`](./src/main/java/com/systemdesign/lld/restaurant/models/BaseBill.java)
- [`Bill.java`](./src/main/java/com/systemdesign/lld/restaurant/models/Bill.java)
- [`BillComponent.java`](./src/main/java/com/systemdesign/lld/restaurant/models/BillComponent.java)
- [`Chef.java`](./src/main/java/com/systemdesign/lld/restaurant/models/Chef.java)
- [`Menu.java`](./src/main/java/com/systemdesign/lld/restaurant/models/Menu.java)
- [`MenuItem.java`](./src/main/java/com/systemdesign/lld/restaurant/models/MenuItem.java)
- [`Order.java`](./src/main/java/com/systemdesign/lld/restaurant/models/Order.java)
- [`OrderItem.java`](./src/main/java/com/systemdesign/lld/restaurant/models/OrderItem.java)
- [`Restaurant.java`](./src/main/java/com/systemdesign/lld/restaurant/models/Restaurant.java)
- [`Staff.java`](./src/main/java/com/systemdesign/lld/restaurant/models/Staff.java)
- [`Table.java`](./src/main/java/com/systemdesign/lld/restaurant/models/Table.java)
- [`Waiter.java`](./src/main/java/com/systemdesign/lld/restaurant/models/Waiter.java)

**observer**

- [`OrderObserver.java`](./src/main/java/com/systemdesign/lld/restaurant/observer/OrderObserver.java)

**states**

- [`OrderItemState.java`](./src/main/java/com/systemdesign/lld/restaurant/states/OrderItemState.java)
- [`OrderedState.java`](./src/main/java/com/systemdesign/lld/restaurant/states/OrderedState.java)
- [`PreparingState.java`](./src/main/java/com/systemdesign/lld/restaurant/states/PreparingState.java)
- [`ReadyForPickupState.java`](./src/main/java/com/systemdesign/lld/restaurant/states/ReadyForPickupState.java)
- [`ServedState.java`](./src/main/java/com/systemdesign/lld/restaurant/states/ServedState.java)

**tests**

- [`RestaurantTest.java`](./src/test/java/com/systemdesign/lld/restaurant/RestaurantTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.restaurant.RestaurantTest
java -cp out com.systemdesign.lld.restaurant.RestaurantManagementSystemDemo
java -cp out com.systemdesign.lld.restaurant.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] serviceAndBill
  [PASS] noDoubleSeating
  [PASS] kitchenOrder
  [PASS] calendar
  [PASS] inventoryAndBill
  [PASS] competingHosts
  [PASS] tableToBill
Results: 7 passed, 0 failed
[226, 225]
578
Verified competingHosts
```
