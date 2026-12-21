# Design Online Food Delivery Service

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Restaurant search`, `Agent assignment`, `Order lifecycle`, `Observer`

`FoodDeliveryService` finds restaurants and places orders. `RestaurantSearchStrategy` selects matches by location or menu. `DeliveryAssignmentStrategy` chooses an available `DeliveryAgent`, and `Order` reports changes to its observers.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-online-food-delivery-service#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  Two orders become ready near the same courier. Both searches can return the same candidate. Only one order may change that courier from available to assigned.

**Trace the demo** · [FoodDeliveryServiceDemo](./src/main/java/com/systemdesign/lld/fooddelivery/FoodDeliveryServiceDemo.java)

The city search returns two restaurants. Filtering for pizza selects Pizza Palace. Combining proximity and a burger search selects Burger Barn.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why keep search and assignment separate?** | A customer searches restaurants by city, menu or proximity. A ready order needs an eligible courier. Both involve location, but they rank different candidates. |
| **What if cancellation races with dispatch?** | Recheck the order status before assigning a courier. A cancelled order cannot retain an agent, and a rejected assignment must leave the agent available. |
| **How should live tracking reach the customer?** | Associate position updates with the assigned agent and order. Notify interested clients only after the updated order state is consistent. |
| **When should the delivery fee be fixed?** | Calculate the distance and demand adjustment before confirming the order. Retain the quoted amount so later changes in courier supply do not rewrite it. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class OrderStatus {
        <<enumeration>>
        PENDING
        CONFIRMED
        PREPARING
        READY_FOR_PICKUP
        OUT_FOR_DELIVERY
        DELIVERED
        CANCELLED
    }

    class OrderObserver {
        <<interface>>
        +onUpdate(Order order) void
    }

    class Address {
        -String street
        -String city
        -String zipCode
        -double latitude
        -double longitude
        +distanceTo(Address other) double
    }

    class User {
        <<abstract>>
        -String id
        -String name
        -String phone
    }

    class Customer {
        -Address address
        -List~Order~ orderHistory
        +addOrderToHistory(Order order) void
        +onUpdate(Order order) void
    }

    class DeliveryAgent {
        -AtomicBoolean isAvailable
        -Address currentLocation
        +onUpdate(Order order) void
    }

    class MenuItem {
        -String id
        -String name
        -double price
        -boolean available
    }

    class Menu {
        -Map~String, MenuItem~ items
        +addItem(MenuItem item) void
        +getItem(String id) MenuItem
    }

    class Restaurant {
        -String id
        -String name
        -Address address
        -Menu menu
        +addToMenu(MenuItem item) void
        +onUpdate(Order order) void
    }

    class OrderItem {
        -MenuItem item
        -int quantity
        +getSubtotal() double
    }

    class Order {
        -String id
        -Customer customer
        -Restaurant restaurant
        -List~OrderItem~ items
        -OrderStatus status
        -DeliveryAgent deliveryAgent
        -List~OrderObserver~ observers
        +addObserver(OrderObserver observer) void
        +setStatus(OrderStatus newStatus) void
        +cancel() boolean
        +assignDeliveryAgent(DeliveryAgent agent) void
        +getTotalAmount() double
    }

    class DeliveryAssignmentStrategy {
        <<interface>>
        +findAgent(Order order, List~DeliveryAgent~ agents) Optional~DeliveryAgent~
    }

    class NearestAvailableAgentStrategy {
        +findAgent(Order order, List~DeliveryAgent~ availableAgents) Optional~DeliveryAgent~
    }

    class RestaurantSearchStrategy {
        <<interface>>
        +filter(List~Restaurant~ allRestaurants) List~Restaurant~
    }

    class SearchByCityStrategy {
        -String city
        +filter(List~Restaurant~ allRestaurants) List~Restaurant~
    }

    class SearchByMenuKeywordStrategy {
        -String keyword
        +filter(List~Restaurant~ allRestaurants) List~Restaurant~
    }

    class SearchByProximityStrategy {
        -Address userLocation
        -double maxDistance
        +filter(List~Restaurant~ allRestaurants) List~Restaurant~
    }

    class FoodDeliveryService {
        -FoodDeliveryService instance
        -Map~String, Customer~ customers
        -Map~String, Restaurant~ restaurants
        -Map~String, DeliveryAgent~ deliveryAgents
        -Map~String, Order~ orders
        -DeliveryAssignmentStrategy assignmentStrategy
        +getInstance() FoodDeliveryService
        +placeOrder(String customerId, String restaurantId, List~OrderItem~ items) Order
        +updateOrderStatus(String orderId, OrderStatus newStatus) void
        +searchRestaurants(List~RestaurantSearchStrategy~ strategies) List~Restaurant~
    }

    OrderObserver <|.. User
    User <|-- Customer
    User <|-- DeliveryAgent
    OrderObserver <|.. Restaurant
    RestaurantSearchStrategy <|.. SearchByCityStrategy
    RestaurantSearchStrategy <|.. SearchByMenuKeywordStrategy
    RestaurantSearchStrategy <|.. SearchByProximityStrategy
    DeliveryAssignmentStrategy <|.. NearestAvailableAgentStrategy
    Customer *-- Address
    DeliveryAgent *-- Address
    Restaurant *-- Address
    Restaurant *-- Menu
    Menu o--> MenuItem
    OrderItem --> MenuItem
    Order *-- OrderItem
    Order --> Customer
    Order --> Restaurant
    Order --> DeliveryAgent
    Order o--> OrderObserver
    Order --> OrderStatus
    FoodDeliveryService o--> Customer
    FoodDeliveryService o--> Restaurant
    FoodDeliveryService o--> DeliveryAgent
    FoodDeliveryService o--> Order
    FoodDeliveryService --> DeliveryAssignmentStrategy
    FoodDeliveryService ..> RestaurantSearchStrategy
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Find the nearest available agent | $O(A)$ | $O(1)$ | Scan A agents with constant-time distance comparisons. |
| Total the order | $O(I)$ | $O(1)$ | Accumulate price times quantity over I items. |

---

## Project Layout

```text
design-online-food-delivery-service/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/fooddelivery/
    │   ├── enum/
    │   │   └── OrderStatus.java                     # PENDING, CONFIRMED, PREPARING, READY_FOR_PICKUP …
    │   ├── models/
    │   │   ├── Address.java                         # distanceTo()
    │   │   ├── Customer.java                        # addOrderToHistory(), onUpdate()
    │   │   ├── DeliveryAgent.java                   # User · onUpdate()
    │   │   ├── Menu.java                            # addItem()
    │   │   ├── MenuItem.java                        # id, name, price, available
    │   │   ├── Order.java                           # addObserver(), notifyObservers()
    │   │   ├── OrderItem.java                       # item, quantity
    │   │   ├── Restaurant.java                      # addToMenu(), onUpdate()
    │   │   └── User.java                            # id, name, phone
    │   ├── observer/
    │   │   └── OrderObserver.java                   # onUpdate()
    │   ├── strategies/
    │   │   ├── assignment/
    │   │   │   └── DeliveryAssignmentStrategy.java  # DeliveryAssignmentStrategy, NearestAvailableAgentStrategy
    │   │   └── search/
    │   │       └── RestaurantSearchStrategy.java    # RestaurantSearchStrategy, SearchByCityStrategy, SearchByMenuKeywordStrategy, SearchByProximityStrategy
    │   ├── FoodDeliveryService.java                 # registerCustomer(), registerRestaurant()
    │   └── FoodDeliveryServiceDemo.java             # Run the course scenarios
    └── test/java/com/systemdesign/lld/fooddelivery/
        └── FoodDeliveryTest.java                    # Distance between delivery addresses
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `enum` | [OrderStatus.java](./src/main/java/com/systemdesign/lld/fooddelivery/enum/OrderStatus.java) |
| `models` | [Address.java](./src/main/java/com/systemdesign/lld/fooddelivery/models/Address.java) · [Customer.java](./src/main/java/com/systemdesign/lld/fooddelivery/models/Customer.java) · [DeliveryAgent.java](./src/main/java/com/systemdesign/lld/fooddelivery/models/DeliveryAgent.java) · [Menu.java](./src/main/java/com/systemdesign/lld/fooddelivery/models/Menu.java) · [MenuItem.java](./src/main/java/com/systemdesign/lld/fooddelivery/models/MenuItem.java) · [Order.java](./src/main/java/com/systemdesign/lld/fooddelivery/models/Order.java) · [OrderItem.java](./src/main/java/com/systemdesign/lld/fooddelivery/models/OrderItem.java) · [Restaurant.java](./src/main/java/com/systemdesign/lld/fooddelivery/models/Restaurant.java) · [User.java](./src/main/java/com/systemdesign/lld/fooddelivery/models/User.java) |
| `observer` | [OrderObserver.java](./src/main/java/com/systemdesign/lld/fooddelivery/observer/OrderObserver.java) |
| `strategies/assignment` | [DeliveryAssignmentStrategy.java](./src/main/java/com/systemdesign/lld/fooddelivery/strategies/assignment/DeliveryAssignmentStrategy.java) |
| `strategies/search` | [RestaurantSearchStrategy.java](./src/main/java/com/systemdesign/lld/fooddelivery/strategies/search/RestaurantSearchStrategy.java) |
| Main | [FoodDeliveryService.java](./src/main/java/com/systemdesign/lld/fooddelivery/FoodDeliveryService.java) · [FoodDeliveryServiceDemo.java](./src/main/java/com/systemdesign/lld/fooddelivery/FoodDeliveryServiceDemo.java) |
| Local test | [FoodDeliveryTest.java](./src/test/java/com/systemdesign/lld/fooddelivery/FoodDeliveryTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-online-food-delivery-service#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-online-food-delivery-service#5-run-and-test)

From this folder, run the local check for **distance between delivery addresses** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.fooddelivery.FoodDeliveryTest
java -cp "$classes" com.systemdesign.lld.fooddelivery.FoodDeliveryServiceDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Distance between delivery addresses

--- 1. Searching for Restaurants ---

(A) Restaurants in 'Springfield':
  - Pizza Palace
  - Burger Barn

(B) Restaurants near Alice (within 0.01 distance units):
  - Pizza Palace (Distance: 0.0014)
  - Burger Barn (Distance: 0.0022)

(C) Restaurants that serve 'Pizza':
  - Pizza Palace

(D) Burger joints near Alice:
  - Burger Barn

--- 2. Browsing a Menu ---

Menu for 'Pizza Palace':
  - Margherita Pizza: $12.99
  - Veggie Pizza: $11.99

--- 3. Placing an Order ---

Alice is ordering 'Margherita Pizza' from 'Pizza Palace'.
--- Notification for Customer Alice ---
  Order cf21ede3-2107-4373-82ec-82036e15c2b5 is now PENDING.
-------------------------------------

--- Notification for Restaurant Pizza Palace ---
  Order cf21ede3-2107-4373-82ec-82036e15c2b5 has been updated to PENDING.
---------------------------------------

Order cf21ede3-2107-4373-82ec-82036e15c2b5 placed by Alice at Pizza Palace.
Order total: $12.99

--- Restaurant confirms the order ---
--- Notification for Customer Alice ---
  Order cf21ede3-2107-4373-82ec-82036e15c2b5 is now CONFIRMED.
-------------------------------------

--- Notification for Restaurant Pizza Palace ---
  Order cf21ede3-2107-4373-82ec-82036e15c2b5 has been updated to CONFIRMED.
---------------------------------------


--- Restaurant starts preparing the order ---
--- Notification for Customer Alice ---
  Order cf21ede3-2107-4373-82ec-82036e15c2b5 is now PREPARING.
-------------------------------------

--- Notification for Restaurant Pizza Palace ---
  Order cf21ede3-2107-4373-82ec-82036e15c2b5 has been updated to PREPARING.
---------------------------------------


--- Order is ready for pickup ---
System will now find the nearest available delivery agent...
--- Notification for Customer Alice ---
  Order cf21ede3-2107-4373-82ec-82036e15c2b5 is now READY_FOR_PICKUP.
-------------------------------------

--- Notification for Restaurant Pizza Palace ---
  Order cf21ede3-2107-4373-82ec-82036e15c2b5 has been updated to READY_FOR_PICKUP.
---------------------------------------

Agent Bob (dist: 0.01) assigned to order cf21ede3-2107-4373-82ec-82036e15c2b5.
--- Notification for Customer Alice ---
  Order cf21ede3-2107-4373-82ec-82036e15c2b5 is now OUT_FOR_DELIVERY.
-------------------------------------

--- Notification for Restaurant Pizza Palace ---
  Order cf21ede3-2107-4373-82ec-82036e15c2b5 has been updated to OUT_FOR_DELIVERY.
---------------------------------------

--- Notification for Delivery Agent Bob ---
  Order cf21ede3-2107-4373-82ec-82036e15c2b5 update: Status is OUT_FOR_DELIVERY.
-------------------------------------------


--- Agent delivers the order ---
--- Notification for Customer Alice ---
  Order cf21ede3-2107-4373-82ec-82036e15c2b5 is now DELIVERED.
-------------------------------------

--- Notification for Restaurant Pizza Palace ---
  Order cf21ede3-2107-4373-82ec-82036e15c2b5 has been updated to DELIVERED.
---------------------------------------

--- Notification for Delivery Agent Bob ---
  Order cf21ede3-2107-4373-82ec-82036e15c2b5 update: Status is DELIVERED.
-------------------------------------------
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-online-food-delivery-service#6-concurrency-and-thread-safety)

A concurrent registry protects individual entries. Selecting the nearest available agent and marking that agent busy must agree across orders.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
private final AtomicBoolean isAvailable = new AtomicBoolean(true);

public boolean claim() {

    return isAvailable.compareAndSet(true, false);
}

DeliveryAgent agent = assignmentStrategy.findAgent(order, availableAgents).orElse(null);
if (agent != null && agent.claim()) {
    order.assignDeliveryAgent(agent);
    order.setStatus(OrderStatus.OUT_FOR_DELIVERY);
}
```

```java
private int stock;

public synchronized boolean reserve(int quantity) {
    if (stock < quantity) {
        return false;
    }
    stock -= quantity;
    if (stock == 0) {
        this.available = false;
    }
    return true;
}
```

```java
private final List<OrderObserver> observers = new CopyOnWriteArrayList<>();

public synchronized void setStatus(OrderStatus newStatus) {
    if (this.status != newStatus) {
        this.status = newStatus;
        notifyObservers();
    }
}

private void notifyObservers() {
    observers.forEach(o -> o.onUpdate(this));
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-online-food-delivery-service#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Real-Time Order Tracking</summary>

```java
public interface LocationObserver {
    void onLocationUpdate(Order order, Address location);
}

public void reportLocation(Order order, Address location) {
    setCurrentLocation(location);
    order.broadcastLocation(location);
}
```

</details>

<details>
<summary>Surge and Dynamic Delivery Pricing</summary>

```java
public interface DeliveryPricingStrategy {
    double calculateFee(Order order);
}

public class SurgePricingStrategy implements DeliveryPricingStrategy {
    private final double baseFee;
    private final Supplier<Double> demandFactor;

    public SurgePricingStrategy(double baseFee, Supplier<Double> demandFactor) {
        this.baseFee = baseFee;
        this.demandFactor = demandFactor;
    }

    @Override
    public double calculateFee(Order order) {
        return baseFee * demandFactor.get();
    }
}
```

</details>

<details>
<summary>Ratings and Reviews</summary>

```java
public interface Rateable {
    void addRating(int stars);
    double getAverageRating();
}

public void submitReview(String orderId, int restaurantStars, int agentStars) {
    Order order = orders.get(orderId);
    if (order == null || order.getStatus() != OrderStatus.DELIVERED) {
        throw new IllegalStateException("Order is not eligible for review");
    }
    order.getRestaurant().addRating(restaurantStars);
    order.getDeliveryAgent().addRating(agentStars);
}
```

</details>
