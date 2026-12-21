# Design Online Food Delivery Service

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Menu pricing, delivery workflow

Place an order from one restaurant, track preparation, assign a courier at pickup and confirm delivery.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class FoodDeliveryServiceDemo {
        +main()
    }
    class FoodDeliveryService {
        +menu()
        +place()
        +track()
        +advance()
    }
    class Address {
        +distance()
    }
    class Restaurant
    class Order {
        +status()
    }
    class Menu {
        +prices()
    }
    class Customer
    class RestaurantSearchStrategy
    FoodDeliveryServiceDemo ..> FoodDeliveryService
    FoodDeliveryService ..> Address
    FoodDeliveryService ..> Restaurant
    FoodDeliveryService ..> Order
    Restaurant ..> Address
    Restaurant ..> Menu
    Customer ..> Address
    RestaurantSearchStrategy ..> Restaurant
```

### Rules and scope

The price is fixed at checkout. Only the restaurant can advance preparation. A courier can carry one order at a time. Customers can cancel before preparation starts.

## Complexity and Trade-offs

Placing an order scans K items. A single monitor protects the courier set and order transitions. Actor names stand in for authenticated identities.

## Extensions

Quantity limits, live courier positions, dynamic fees, customer ratings and reviews.

Distance uses a city grid. The delivery fee includes current courier load. A delivered order permits one review by its customer.

## Concurrency and Thread Safety

Inventory is checked before any line is deducted. Courier assignment and order changes use one monitor. Position listeners receive immutable coordinates outside the lock.

## Test Coverage

- **Behavior**  [`tracking`](./src/test/java/com/systemdesign/lld/fooddelivery/FoodDeliveryTest.java), [`cancellation`](./src/test/java/com/systemdesign/lld/fooddelivery/FoodDeliveryTest.java), [`courierExclusivity`](./src/test/java/com/systemdesign/lld/fooddelivery/FoodDeliveryTest.java), [`locationAndReview`](./src/test/java/com/systemdesign/lld/fooddelivery/FoodDeliveryTest.java), [`cancelRestores`](./src/test/java/com/systemdesign/lld/fooddelivery/FoodDeliveryTest.java), [`searchToOrder`](./src/test/java/com/systemdesign/lld/fooddelivery/FoodDeliveryTest.java)
- **Concurrency**  [`limitedStock`](./src/main/java/com/systemdesign/lld/fooddelivery/concurrency/ConcurrencyDemo.java)

The course tree labels one directory `enum`. Its Java package is `enums` because `enum` is a keyword. IDEs that infer package names from directories may flag the mismatch. The commands below compile the files explicitly.

## Project Layout

**Entry points**

- [`FoodDeliveryService.java`](./src/main/java/com/systemdesign/lld/fooddelivery/FoodDeliveryService.java)
- [`FoodDeliveryServiceDemo.java`](./src/main/java/com/systemdesign/lld/fooddelivery/FoodDeliveryServiceDemo.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/fooddelivery/concurrency/ConcurrencyDemo.java)

**enum**

- [`OrderStatus.java`](./src/main/java/com/systemdesign/lld/fooddelivery/enum/OrderStatus.java)

**models**

- [`Address.java`](./src/main/java/com/systemdesign/lld/fooddelivery/models/Address.java)
- [`Customer.java`](./src/main/java/com/systemdesign/lld/fooddelivery/models/Customer.java)
- [`DeliveryAgent.java`](./src/main/java/com/systemdesign/lld/fooddelivery/models/DeliveryAgent.java)
- [`Menu.java`](./src/main/java/com/systemdesign/lld/fooddelivery/models/Menu.java)
- [`MenuItem.java`](./src/main/java/com/systemdesign/lld/fooddelivery/models/MenuItem.java)
- [`Order.java`](./src/main/java/com/systemdesign/lld/fooddelivery/models/Order.java)
- [`OrderItem.java`](./src/main/java/com/systemdesign/lld/fooddelivery/models/OrderItem.java)
- [`Restaurant.java`](./src/main/java/com/systemdesign/lld/fooddelivery/models/Restaurant.java)
- [`User.java`](./src/main/java/com/systemdesign/lld/fooddelivery/models/User.java)

**observer**

- [`OrderObserver.java`](./src/main/java/com/systemdesign/lld/fooddelivery/observer/OrderObserver.java)

**strategies/assignment**

- [`DeliveryAssignmentStrategy.java`](./src/main/java/com/systemdesign/lld/fooddelivery/strategies/assignment/DeliveryAssignmentStrategy.java)

**strategies/search**

- [`RestaurantSearchStrategy.java`](./src/main/java/com/systemdesign/lld/fooddelivery/strategies/search/RestaurantSearchStrategy.java)

**tests**

- [`FoodDeliveryTest.java`](./src/test/java/com/systemdesign/lld/fooddelivery/FoodDeliveryTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.fooddelivery.FoodDeliveryTest
java -cp out com.systemdesign.lld.fooddelivery.FoodDeliveryServiceDemo
java -cp out com.systemdesign.lld.fooddelivery.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] tracking
  [PASS] cancellation
  [PASS] courierExclusivity
  [PASS] locationAndReview
  [PASS] cancelRestores
  [PASS] limitedStock
  [PASS] searchToOrder
Results: 7 passed, 0 failed
Food and delivery = 325
Verified limitedStock
```
