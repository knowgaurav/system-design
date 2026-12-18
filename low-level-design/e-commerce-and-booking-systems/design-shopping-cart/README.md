# Design Shopping Cart

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Cart lifecycle`, `Discount Strategy`, `Observer`

`Cart` groups `CartItem` objects by product ID. `DiscountStrategy` computes savings, while `CartObserver` receives changes such as checkout or abandonment. `ShoppingCartService` coordinates the customer’s cart.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.2 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-shopping-cart#3-2-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  Two units of one product are already in the cart. Adding a third changes one line’s quantity. A buy-two-get-one policy can now discount one unit.

**Trace the demo** · [ShoppingCartDemo](./src/main/java/com/systemdesign/lld/shoppingcart/ShoppingCartDemo.java)

Switching to the fixed discount removes 100 from the basket total. Checkout records 1,330 and moves the cart to `CHECKED_OUT`, after which edits fail.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why keep quantity on CartItem?** | `Product` represents catalog data. Two customers can choose different quantities of the same product without changing the catalog. |
| **Does discount order matter?** | Starting from 100, taking 10% off then subtracting 10 gives 80. Subtracting 10 first and applying 10% gives 81. Define the order before allowing stacked coupons. |
| **What happens if checkout and expiry overlap?** | Test the current status and commit one terminal transition atomically. Only the winning transition should notify observers. |
| **Does saving for later preserve the discount?** | A saved item leaves the active subtotal. When restored, recompute coupon eligibility from the new cart contents. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class ProductCategory {
        <<enumeration>>
        ELECTRONICS
        CLOTHING
        GROCERIES
        BOOKS
        HOME_AND_KITCHEN
    }

    class CartStatus {
        <<enumeration>>
        ACTIVE
        CHECKED_OUT
        ABANDONED
    }

    class DiscountType {
        <<enumeration>>
        PERCENTAGE
        FLAT_AMOUNT
        BUY_X_GET_Y_FREE
    }

    class CartException {
        +CartException(String message)
    }

    class Product {
        -String id
        -String name
        -double price
        -ProductCategory category
        -int maxQuantityPerCart
    }

    class CartItem {
        -Product product
        -int quantity
        -double priceAtAddition
        +getSubtotal() double
    }

    class Customer {
        -String id
        -String name
        -String email
    }

    class DiscountStrategy {
        <<interface>>
        +calculateDiscount(List~CartItem~ items) double
        +getDescription() String
        +getType() DiscountType
    }

    class CartObserver {
        <<interface>>
        +onItemAdded(Cart cart, CartItem item) void
        +onItemRemoved(Cart cart, CartItem item) void
        +onCartCheckedOut(Cart cart) void
    }

    class PercentageDiscountStrategy {
        -double percentage
        +calculateDiscount(List~CartItem~ items) double
        +getDescription() String
        +getType() DiscountType
    }

    class FlatAmountDiscountStrategy {
        -double amount
        +calculateDiscount(List~CartItem~ items) double
        +getDescription() String
        +getType() DiscountType
    }

    class BuyXGetYFreeStrategy {
        -int buyCount
        -int freeCount
        -ProductCategory category
        +calculateDiscount(List~CartItem~ items) double
        +getDescription() String
        +getType() DiscountType
    }

    class CartEventLogger {
        +onItemAdded(Cart cart, CartItem item) void
        +onItemRemoved(Cart cart, CartItem item) void
        +onCartCheckedOut(Cart cart) void
    }

    class AbandonedCartAlertObserver {
        -long lastActivityTime
        +onItemAdded(Cart cart, CartItem item) void
        +onItemRemoved(Cart cart, CartItem item) void
        +onCartCheckedOut(Cart cart) void
    }

    class Cart {
        -String id
        -Customer customer
        -Map~String, CartItem~ items
        -CartStatus status
        -DiscountStrategy discountStrategy
        -List~CartObserver~ observers
        +addItem(Product product, int quantity) void
        +removeItem(String productId) void
        +checkout() void
        +getTotal() double
    }

    class ShoppingCartService {
        -ShoppingCartService instance
        -Map~String, Cart~ carts
        +getInstance() ShoppingCartService
        +createCart(Customer customer) Cart
    }

    Product --> ProductCategory : categorized by
    CartItem --> Product : references
    Cart *-- CartItem : contains
    Cart --> CartStatus : tracks
    Cart --> Customer : belongs to
    Cart --> DiscountStrategy : uses
    Cart --> CartObserver : notifies
    Cart ..> CartException : throws
    DiscountStrategy <|.. PercentageDiscountStrategy
    DiscountStrategy <|.. FlatAmountDiscountStrategy
    DiscountStrategy <|.. BuyXGetYFreeStrategy
    DiscountStrategy --> DiscountType : identifies
    BuyXGetYFreeStrategy --> ProductCategory : targets
    CartObserver <|.. CartEventLogger
    CartObserver <|.. AbandonedCartAlertObserver
    ShoppingCartService --> Cart : manages
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Change quantity | $O(1)$ | $O(1)$ | Expected lookup by product ID. |
| Compute a total | $O(N)$ | $O(1)$ | Scan N lines with a single-pass policy. |

---

## Project Layout

```text
design-shopping-cart/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/shoppingcart/
    │   ├── enums/
    │   │   ├── CartStatus.java                  # ACTIVE, CHECKED_OUT, ABANDONED
    │   │   ├── DiscountType.java                # PERCENTAGE, FLAT_AMOUNT, BUY_X_GET_Y_FREE
    │   │   └── ProductCategory.java             # ELECTRONICS, CLOTHING, GROCERIES, BOOKS …
    │   ├── exceptions/
    │   │   └── CartException.java               # Invalid cart operation
    │   ├── models/
    │   │   ├── CartItem.java                    # product, quantity, priceAtAddition
    │   │   ├── Customer.java                    # id, name, email
    │   │   └── Product.java                     # id, name, price, category
    │   ├── observers/
    │   │   ├── AbandonedCartAlertObserver.java  # onItemAdded(), onItemRemoved()
    │   │   ├── CartEventLogger.java             # onItemAdded(), onItemRemoved()
    │   │   └── CartObserver.java                # onItemAdded(), onItemRemoved()
    │   ├── strategies/
    │   │   ├── BuyXGetYFreeStrategy.java        # DiscountStrategy · calculateDiscount()
    │   │   ├── DiscountStrategy.java            # calculateDiscount()
    │   │   ├── FlatAmountDiscountStrategy.java  # DiscountStrategy · calculateDiscount()
    │   │   └── PercentageDiscountStrategy.java  # DiscountStrategy · calculateDiscount()
    │   ├── Cart.java                            # addItem(), removeItem()
    │   ├── ShoppingCartDemo.java                # Run the course scenarios
    │   └── ShoppingCartService.java             # createCart()
    └── test/java/com/systemdesign/lld/shoppingcart/
        └── ShoppingCartTest.java                # Item quantities and discount
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `enums` | [CartStatus.java](./src/main/java/com/systemdesign/lld/shoppingcart/enums/CartStatus.java) · [DiscountType.java](./src/main/java/com/systemdesign/lld/shoppingcart/enums/DiscountType.java) · [ProductCategory.java](./src/main/java/com/systemdesign/lld/shoppingcart/enums/ProductCategory.java) |
| `exceptions` | [CartException.java](./src/main/java/com/systemdesign/lld/shoppingcart/exceptions/CartException.java) |
| `models` | [CartItem.java](./src/main/java/com/systemdesign/lld/shoppingcart/models/CartItem.java) · [Customer.java](./src/main/java/com/systemdesign/lld/shoppingcart/models/Customer.java) · [Product.java](./src/main/java/com/systemdesign/lld/shoppingcart/models/Product.java) |
| `observers` | [AbandonedCartAlertObserver.java](./src/main/java/com/systemdesign/lld/shoppingcart/observers/AbandonedCartAlertObserver.java) · [CartEventLogger.java](./src/main/java/com/systemdesign/lld/shoppingcart/observers/CartEventLogger.java) · [CartObserver.java](./src/main/java/com/systemdesign/lld/shoppingcart/observers/CartObserver.java) |
| `strategies` | [BuyXGetYFreeStrategy.java](./src/main/java/com/systemdesign/lld/shoppingcart/strategies/BuyXGetYFreeStrategy.java) · [DiscountStrategy.java](./src/main/java/com/systemdesign/lld/shoppingcart/strategies/DiscountStrategy.java) · [FlatAmountDiscountStrategy.java](./src/main/java/com/systemdesign/lld/shoppingcart/strategies/FlatAmountDiscountStrategy.java) · [PercentageDiscountStrategy.java](./src/main/java/com/systemdesign/lld/shoppingcart/strategies/PercentageDiscountStrategy.java) |
| Main | [Cart.java](./src/main/java/com/systemdesign/lld/shoppingcart/Cart.java) · [ShoppingCartDemo.java](./src/main/java/com/systemdesign/lld/shoppingcart/ShoppingCartDemo.java) · [ShoppingCartService.java](./src/main/java/com/systemdesign/lld/shoppingcart/ShoppingCartService.java) |
| Local test | [ShoppingCartTest.java](./src/test/java/com/systemdesign/lld/shoppingcart/ShoppingCartTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-shopping-cart#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-shopping-cart#5-run-and-test)

From this folder, run the local check for **item quantities and discount** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.shoppingcart.ShoppingCartTest
java -cp "$classes" com.systemdesign.lld.shoppingcart.ShoppingCartDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Item quantities and discount

=== Shopping Cart Demo ===

Created cart CART-1 for Alice
[LOG] Item added to cart CART-1: 1x Laptop @ $1200.00
[LOG] Item added to cart CART-1: 2x Clean Code @ $40.00
[LOG] Item added to cart CART-1: 1x Headphones @ $150.00

Subtotal: $1430.00
Applied discount: 10% off
Total after discount: $1287.00

Switched discount: $100 off
Total after discount: $1330.00

Checking out...
[LOG] Cart CART-1 checked out. Total: $1330.00
Cart status: CHECKED_OUT
Expected error: Cannot modify cart. Cart status is CHECKED_OUT

=== Demo Complete ===
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-shopping-cart#6-concurrency-and-thread-safety)

Cart mutations synchronize on the cart. A checkout needs a consistent view of quantities, discounts and state. Concurrent edits after the price calculation can invalidate the amount.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
synchronized void addItem(Product product, int quantity) {
    validateActive();
    CartItem existing = items.get(product.getId());
    int currentQuantity = (existing != null) ? existing.getQuantity() : 0;
    int newTotal = currentQuantity + quantity;

}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-shopping-cart#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Coupon Codes</summary>

```java
class Coupon {
    private final String code;
    private final DiscountStrategy strategy;
    private final long expiryTime;

    Coupon(String code, DiscountStrategy strategy, long expiryTime) {
        this.code = code;
        this.strategy = strategy;
        this.expiryTime = expiryTime;
    }

    boolean isValid() {
        return System.currentTimeMillis() < expiryTime;
    }

    String getCode() { return code; }
    DiscountStrategy getStrategy() { return strategy; }
}
```

```java
class CouponManager {
    private final ConcurrentHashMap<String, Coupon> coupons = new ConcurrentHashMap<>();

    void registerCoupon(Coupon coupon) {
        coupons.put(coupon.getCode(), coupon);
    }

    DiscountStrategy redeemCoupon(String code) {
        Coupon coupon = coupons.get(code);
        if (coupon == null) {
            throw new CartException("Invalid coupon code: " + code);
        }
        if (!coupon.isValid()) {
            throw new CartException("Coupon expired: " + code);
        }
        return coupon.getStrategy();
    }
}
```

</details>

<details>
<summary>Composite Discount Stacking</summary>

```java
class CompositeDiscountStrategy implements DiscountStrategy {
    private final List<DiscountStrategy> strategies;

    CompositeDiscountStrategy(List<DiscountStrategy> strategies) {
        this.strategies = new ArrayList<>(strategies);
    }

    @Override
    public double calculateDiscount(List<CartItem> items) {
        double totalDiscount = 0;
        for (DiscountStrategy strategy : strategies) {
            totalDiscount += strategy.calculateDiscount(items);
        }

        double subtotal = items.stream().mapToDouble(CartItem::getSubtotal).sum();
        return Math.min(totalDiscount, subtotal);
    }

    @Override
    public String getDescription() {
        return strategies.stream()
            .map(DiscountStrategy::getDescription)
            .reduce((a, b) -> a + " + " + b)
            .orElse("No discounts");
    }

    @Override
    public DiscountType getType() {
        return DiscountType.PERCENTAGE;
    }
}
```

</details>

<details>
<summary>Wishlist / Save for Later</summary>

```java
private final ConcurrentHashMap<String, CartItem> savedItems = new ConcurrentHashMap<>();

synchronized void saveForLater(String productId) {
    validateActive();
    CartItem item = items.remove(productId);
    if (item == null) {
        throw new CartException("Product " + productId + " not found in cart");
    }
    savedItems.put(productId, item);
}

synchronized void moveToCart(String productId) {
    validateActive();
    CartItem item = savedItems.remove(productId);
    if (item == null) {
        throw new CartException("Product " + productId + " not found in saved items");
    }
    items.put(productId, item);
    notifyItemAdded(item);
}
```

</details>

<details>
<summary>Auto-Abandon Expired Carts</summary>

```java
class CartExpirationService {
    private final ShoppingCartService cartService;
    private final long expirationMillis;

    CartExpirationService(ShoppingCartService cartService, long expirationMillis) {
        this.cartService = cartService;
        this.expirationMillis = expirationMillis;
    }

    void expireStaleCarts() {
        long now = System.currentTimeMillis();

    }
}
```

</details>
