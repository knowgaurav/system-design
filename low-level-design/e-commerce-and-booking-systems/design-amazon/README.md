# Design Amazon

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Order State`, `Inventory`, `Payment Strategy`, `Observer`

`OnlineShoppingSystem` coordinates search, stock, checkout and order processing. `ShoppingCart` holds the customer’s changing selection. `Order` captures the purchased lines and controls shipping, delivery and cancellation.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-amazon#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  Two customers add the last unit to their carts. The first checkout claims it. If payment fails, restore the reserved quantity once so the next checkout can proceed.

**Trace the demo** · [OnlineShoppingDemo](./src/main/java/com/systemdesign/lld/amazon/OnlineShoppingDemo.java)

Alice’s delivered order rejects cancellation. Bob’s later order fails the inventory check before it can proceed to delivery.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why separate CartItem from OrderLineItem?** | A cart remains editable. An order needs the quantities and purchase prices that applied at checkout even when the catalog changes later. |
| **Which transition prevents incorrect restocking?** | Only an eligible order can move to cancelled. Block repeated cancellation and reject cancellation after shipment before adding stock back. |
| **Why keep PaymentStrategy outside the order state?** | Choosing card or UPI changes payment processing. Shipment and delivery still have the same legal transitions. |
| **Where should a gift-wrapping charge appear?** | Include it in the order total before payment. Preserve that amount with the purchase so a later catalog or cart change cannot alter the charged amount. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class OrderStatus {
        <<enumeration>>
        PLACED
        SHIPPED
        DELIVERED
        CANCELLED
        RETURNED
    }

    class ProductCategory {
        <<enumeration>>
        ELECTRONICS
        BOOKS
        CLOTHING
        HOME_GOODS
        GROCERY
    }

    class Address {
        -String street
        -String city
        -String state
        -String zipCode
        +toString() String
    }

    class Account {
        -String username
        -String password
        -ShoppingCart cart
    }

    class CartItem {
        -Product product
        -int quantity
        +incrementQuantity(int amount) void
        +getPrice() double
    }

    class ShoppingCart {
        -Map~String, CartItem~ items
        +addItem(Product product, int quantity) void
        +removeItem(String productId) void
        +calculateTotal() double
        +clearCart() void
    }

    class OrderLineItem {
        -String productId
        -String productName
        -int quantity
        -double priceAtPurchase
    }

    class Customer {
        -String id
        -String name
        -String email
        -Account account
        -Address shippingAddress
        +update(Order order) void
    }

    class Product {
        #String id
        #String name
        #double price
        #ProductCategory category
    }

    class Builder {
        -String name
        -double price
        +withDescription(String description) Builder
        +withCategory(ProductCategory category) Builder
        +build() Product
    }

    class Order {
        -String id
        -Customer customer
        -List~OrderLineItem~ items
        -double totalAmount
        -OrderStatus status
        -OrderState currentState
        +shipOrder() void
        +deliverOrder() void
        +cancelOrder() void
        +setState(OrderState state) void
        +setStatus(OrderStatus status) void
    }

    class OrderObserver {
        <<interface>>
        +update(Order order) void
    }

    class Subject {
        <<abstract>>
        -List~OrderObserver~ observers
        +addObserver(OrderObserver observer) void
        +notifyObservers(Order order) void
    }

    class OrderState {
        <<interface>>
        +ship(Order order) void
        +deliver(Order order) void
        +cancel(Order order) void
    }

    class PlacedState {
        +ship(Order order) void
        +deliver(Order order) void
        +cancel(Order order) void
    }

    class ShippedState {
        +ship(Order order) void
        +deliver(Order order) void
        +cancel(Order order) void
    }

    class DeliveredState {
        +ship(Order order) void
        +deliver(Order order) void
        +cancel(Order order) void
    }

    class CancelledState {
        +ship(Order order) void
        +deliver(Order order) void
        +cancel(Order order) void
    }

    class PaymentStrategy {
        <<interface>>
        +pay(double amount) boolean
    }

    class UPIPaymentStrategy {
        -String upiId
        +pay(double amount) boolean
    }

    class CreditCardPaymentStrategy {
        -String cardNumber
        +pay(double amount) boolean
    }

    class InventoryService {
        -Map~String, Integer~ stock
        +addStock(Product product, int quantity) void
        +updateStockForOrder(List~OrderLineItem~ items) void
    }

    class OrderService {
        -InventoryService inventoryService
        +createOrder(Customer customer, ShoppingCart cart) Order
    }

    class PaymentService {
        +processPayment(PaymentStrategy strategy, double amount) boolean
    }

    class SearchService {
        -Collection~Product~ productCatalog
        +searchByName(String name) List~Product~
        +searchByCategory(ProductCategory category) List~Product~
    }

    class OutOfStockException {
        +OutOfStockException(String message)
    }

    class OnlineShoppingSystem {
        -OnlineShoppingSystem instance
        -Map~String, Product~ products
        -Map~String, Customer~ customers
        -Map~String, Order~ orders
        -InventoryService inventoryService
        -PaymentService paymentService
        -OrderService orderService
        -SearchService searchService
        +getInstance() OnlineShoppingSystem
        +addProduct(Product product, int initialStock) void
        +registerCustomer(String name, String email, String password, Address address) Customer
        +addToCart(String customerId, Product product, int quantity) void
        +placeOrder(String customerId, PaymentStrategy paymentStrategy) Order
    }

    OrderObserver <|.. Customer
    Subject <|-- Order
    Subject o--> OrderObserver : observers
    OrderState <|.. PlacedState
    OrderState <|.. ShippedState
    OrderState <|.. DeliveredState
    OrderState <|.. CancelledState
    Order o--> OrderState : currentState
    PaymentStrategy <|.. UPIPaymentStrategy
    PaymentStrategy <|.. CreditCardPaymentStrategy
    Product ..> Builder : nested
    Customer *--> Account : has
    Account *--> ShoppingCart : has
    ShoppingCart *--> CartItem : contains
    CartItem --> Product : refers
    Order *--> OrderLineItem : contains
    Order --> Customer : placed by
    Order --> Address : ships to
    PaymentService --> PaymentStrategy : uses
    OrderService --> InventoryService : uses
    InventoryService ..> OutOfStockException : throws
    SearchService o--> Product : catalog
    OnlineShoppingSystem o--> InventoryService
    OnlineShoppingSystem o--> PaymentService
    OnlineShoppingSystem o--> OrderService
    OnlineShoppingSystem o--> SearchService
    OnlineShoppingSystem o--> Product : products
    OnlineShoppingSystem o--> Customer : customers
    OnlineShoppingSystem o--> Order : orders
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Compute cart value | $O(N)$ | $O(1)$ | Sum N lines without allocating an order. |
| Snapshot an order | $O(N)$ | $O(N)$ | Create N purchased line items. |

---

## Project Layout

```text
design-amazon/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/amazon/
    │   ├── enums/
    │   │   ├── OrderStatus.java                # PLACED, SHIPPED, DELIVERED, CANCELLED …
    │   │   └── ProductCategory.java            # ELECTRONICS, BOOKS, CLOTHING, HOME_GOODS …
    │   ├── exceptions/
    │   │   └── OutOfStockException.java        # Requested quantity exceeds inventory
    │   ├── models/
    │   │   ├── Account.java                    # username, password, cart
    │   │   ├── Address.java                    # street, city, state, zipCode
    │   │   ├── CartItem.java                   # incrementQuantity()
    │   │   ├── Customer.java                   # OrderObserver · update()
    │   │   ├── Order.java                      # shipOrder(), deliverOrder()
    │   │   ├── OrderLineItem.java              # productId, productName, quantity, priceAtPurchase
    │   │   ├── Product.java                    # id, name, description, price
    │   │   └── ShoppingCart.java               # addItem(), removeItem()
    │   ├── observers/
    │   │   ├── OrderObserver.java              # update()
    │   │   └── Subject.java                    # addObserver(), removeObserver()
    │   ├── services/
    │   │   ├── InventoryService.java           # addStock(), updateStockForOrder()
    │   │   ├── OrderService.java               # createOrder()
    │   │   ├── PaymentService.java             # processPayment()
    │   │   └── SearchService.java              # searchByName(), searchByCategory()
    │   ├── states/
    │   │   ├── CancelledState.java             # OrderState · ship(), deliver()
    │   │   ├── DeliveredState.java             # OrderState · ship(), deliver()
    │   │   ├── OrderState.java                 # ship(), deliver()
    │   │   ├── PlacedState.java                # OrderState · ship(), deliver()
    │   │   └── ShippedState.java               # OrderState · ship(), deliver()
    │   ├── strategies/
    │   │   ├── CreditCardPaymentStrategy.java  # PaymentStrategy · pay()
    │   │   ├── PaymentStrategy.java            # pay()
    │   │   └── UPIPaymentStrategy.java         # PaymentStrategy · pay()
    │   ├── OnlineShoppingDemo.java             # Run the course scenarios
    │   └── OnlineShoppingSystem.java           # addProduct(), registerCustomer()
    └── test/java/com/systemdesign/lld/amazon/
        └── MarketplaceTest.java                # Basket totals and clearing
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `enums` | [OrderStatus.java](./src/main/java/com/systemdesign/lld/amazon/enums/OrderStatus.java) · [ProductCategory.java](./src/main/java/com/systemdesign/lld/amazon/enums/ProductCategory.java) |
| `exceptions` | [OutOfStockException.java](./src/main/java/com/systemdesign/lld/amazon/exceptions/OutOfStockException.java) |
| `models` | [Account.java](./src/main/java/com/systemdesign/lld/amazon/models/Account.java) · [Address.java](./src/main/java/com/systemdesign/lld/amazon/models/Address.java) · [CartItem.java](./src/main/java/com/systemdesign/lld/amazon/models/CartItem.java) · [Customer.java](./src/main/java/com/systemdesign/lld/amazon/models/Customer.java) · [Order.java](./src/main/java/com/systemdesign/lld/amazon/models/Order.java) · [OrderLineItem.java](./src/main/java/com/systemdesign/lld/amazon/models/OrderLineItem.java) · [Product.java](./src/main/java/com/systemdesign/lld/amazon/models/Product.java) · [ShoppingCart.java](./src/main/java/com/systemdesign/lld/amazon/models/ShoppingCart.java) |
| `observers` | [OrderObserver.java](./src/main/java/com/systemdesign/lld/amazon/observers/OrderObserver.java) · [Subject.java](./src/main/java/com/systemdesign/lld/amazon/observers/Subject.java) |
| `services` | [InventoryService.java](./src/main/java/com/systemdesign/lld/amazon/services/InventoryService.java) · [OrderService.java](./src/main/java/com/systemdesign/lld/amazon/services/OrderService.java) · [PaymentService.java](./src/main/java/com/systemdesign/lld/amazon/services/PaymentService.java) · [SearchService.java](./src/main/java/com/systemdesign/lld/amazon/services/SearchService.java) |
| `states` | [CancelledState.java](./src/main/java/com/systemdesign/lld/amazon/states/CancelledState.java) · [DeliveredState.java](./src/main/java/com/systemdesign/lld/amazon/states/DeliveredState.java) · [OrderState.java](./src/main/java/com/systemdesign/lld/amazon/states/OrderState.java) · [PlacedState.java](./src/main/java/com/systemdesign/lld/amazon/states/PlacedState.java) · [ShippedState.java](./src/main/java/com/systemdesign/lld/amazon/states/ShippedState.java) |
| `strategies` | [CreditCardPaymentStrategy.java](./src/main/java/com/systemdesign/lld/amazon/strategies/CreditCardPaymentStrategy.java) · [PaymentStrategy.java](./src/main/java/com/systemdesign/lld/amazon/strategies/PaymentStrategy.java) · [UPIPaymentStrategy.java](./src/main/java/com/systemdesign/lld/amazon/strategies/UPIPaymentStrategy.java) |
| Main | [OnlineShoppingDemo.java](./src/main/java/com/systemdesign/lld/amazon/OnlineShoppingDemo.java) · [OnlineShoppingSystem.java](./src/main/java/com/systemdesign/lld/amazon/OnlineShoppingSystem.java) |
| Local test | [MarketplaceTest.java](./src/test/java/com/systemdesign/lld/amazon/MarketplaceTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-amazon#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-amazon#5-run-and-test)

The insufficient-stock scenario writes a rejection to standard error. It is an expected part of this demo.

From this folder, run the local check for **basket totals and clearing** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.amazon.MarketplaceTest
java -cp "$classes" com.systemdesign.lld.amazon.OnlineShoppingDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Basket totals and clearing

--- Alice starts shopping ---
Alice added a laptop to her cart.
Alice added a book to her cart.
Alice's cart total: $1545.49

--- Alice proceeds to checkout ---
Processing credit card payment of $1545.49 with card 1234-5678-9876-5432.
Order #06135de6 placed successfully for Alice.

--- Order processing starts ---
Shipping order 06135de6
[Notification for Alice]: Your order #06135de6 status has been updated to: SHIPPED.
Delivering order 06135de6
[Notification for Alice]: Your order #06135de6 status has been updated to: DELIVERED.
Cannot cancel a delivered order.

--- Out of Stock Scenario ---
Bob's order was correctly prevented due to insufficient stock.
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-amazon#6-concurrency-and-thread-safety)

The inventory service serializes stock updates for an order. If payment fails, restore exactly the units reserved for that attempt.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
public synchronized void updateStockForOrder(List<OrderLineItem> items) {

    for (OrderLineItem item : items) {
        if (stock.getOrDefault(item.getProductId(), 0) < item.getQuantity()) {
            throw new OutOfStockException("Not enough stock for product ID: " + item.getProductId());
        }
    }
    for (OrderLineItem item : items) {
        stock.compute(item.getProductId(), (id, current) -> current - item.getQuantity());
    }
}
```

```java
public synchronized void addItem(Product product, int quantity) {

    if (items.containsKey(product.getId())) {
        items.get(product.getId()).incrementQuantity(quantity);
    } else {
        items.put(product.getId(), new CartItem(product, quantity));
    }
}
```

```java
abstract class Subject {

    private final List<OrderObserver> observers = new CopyOnWriteArrayList<>();

    public void addObserver(OrderObserver observer) { observers.add(observer); }
    public void removeObserver(OrderObserver observer) { observers.remove(observer); }
    public void notifyObservers(Order order) {
        for (OrderObserver observer : observers) {
            observer.update(order);
        }
    }
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-amazon#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Product Reviews and Ratings</summary>

```java
class Review {
    private final String customerId;
    private final int rating;
    private final String comment;

}

class ReviewService {
    private final Map<String, List<Review>> reviewsByProduct = new ConcurrentHashMap<>();

    public void addReview(String productId, Review review) {
        reviewsByProduct.computeIfAbsent(productId, k -> new CopyOnWriteArrayList<>()).add(review);
    }

    public double getAverageRating(String productId) {
        List<Review> reviews = reviewsByProduct.getOrDefault(productId, List.of());
        return reviews.stream().mapToInt(Review::getRating).average().orElse(0.0);
    }
}
```

</details>

<details>
<summary>Wishlist and Save for Later</summary>

```java
class Wishlist {
    private final Set<String> productIds = new LinkedHashSet<>();

    public void add(String productId) { productIds.add(productId); }
    public void remove(String productId) { productIds.remove(productId); }
    public Set<String> getProductIds() { return Set.copyOf(productIds); }
}

public void saveForLater(String productId, Wishlist wishlist) {
    if (items.containsKey(productId)) {
        wishlist.add(productId);
        items.remove(productId);
    }
}
```

</details>

<details>
<summary>Recommendation Engine</summary>

```java
interface RecommendationStrategy {
    List<String> recommend(String customerId, Collection<Order> allOrders);
}

class RecommendationService {
    private final RecommendationStrategy strategy;

    public RecommendationService(RecommendationStrategy strategy) {
        this.strategy = strategy;
    }

    public List<String> getRecommendations(String customerId, Collection<Order> orders) {
        return strategy.recommend(customerId, orders);
    }
}
```

</details>

<details>
<summary>Gift Wrapping</summary>

```java
abstract class ProductDecorator extends Product {
    protected Product decoratedProduct;

    public ProductDecorator(Product product) {
        this.decoratedProduct = product;
    }

    @Override
    public String getId() { return decoratedProduct.getId(); }

    @Override
    public String getName() { return decoratedProduct.getName(); }

    @Override
    public double getPrice() { return decoratedProduct.getPrice(); }

    @Override
    public String getDescription() { return decoratedProduct.getDescription(); }

    @Override
    public ProductCategory getCategory() { return decoratedProduct.getCategory(); }
}

class GiftWrapDecorator extends ProductDecorator {
    private static final double GIFT_WRAP_COST = 5.00;

    public GiftWrapDecorator(Product product) {
        super(product);
    }

    @Override
    public double getPrice() {
        return super.getPrice() + GIFT_WRAP_COST;
    }

    @Override
    public String getDescription() {
        return super.getDescription() + " (Gift Wrapped)";
    }
}
```

</details>
