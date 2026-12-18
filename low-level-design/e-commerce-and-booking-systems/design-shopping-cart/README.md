# Design Shopping Cart

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Line items, discount strategy

Merge quantities by SKU, update or remove lines and calculate the checkout total in cents.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class ShoppingCartDemo {
        +main()
    }
    class ShoppingCartService {
        +observe()
        +status()
        +add()
        +coupon()
    }
    class Cart {
        +add()
        +update()
        +items()
        +subtotal()
    }
    class PercentageDiscountStrategy {
        +saving()
    }
    class Product
    class FlatAmountDiscountStrategy {
        +saving()
    }
    class BuyXGetYFreeStrategy {
        +saving()
    }
    class CartStatus
    ShoppingCartDemo ..> ShoppingCartService
    ShoppingCartDemo ..> PercentageDiscountStrategy
    ShoppingCartDemo ..> Product
    ShoppingCartDemo ..> FlatAmountDiscountStrategy
    ShoppingCartService ..> Cart
    ShoppingCartService ..> PercentageDiscountStrategy
    ShoppingCartService ..> Product
    ShoppingCartService ..> FlatAmountDiscountStrategy
    ShoppingCartService ..> BuyXGetYFreeStrategy
    ShoppingCartService ..> CartStatus
    Cart ..> Product
```

### Rules and scope

The first addition fixes a SKU’s unit price. Updating to zero removes a line. A supplied discount function returns the savings and must stay within the subtotal.

## Complexity and Trade-offs

Expected O(1) edits keep the cart simple. Computing a total scans N lines in O(N) and uses checked arithmetic to catch overflow.

## Extensions

Coupon registry, sequential discounts, save for later, wishlist and idle expiry.

Coupon order matters because each percentage uses the remaining balance. An inactivity deadline advances only after a successful edit.

## Concurrency and Thread Safety

A session monitor protects cart mutations and final pricing. Once checked out or abandoned, stale writes fail. A separate session per customer avoids global serialization.

## Test Coverage

- **Behavior**  [`quantityAndDiscount`](./src/test/java/com/systemdesign/lld/shoppingcart/ShoppingCartTest.java), [`priceIntegrity`](./src/test/java/com/systemdesign/lld/shoppingcart/ShoppingCartTest.java), [`immutableBasket`](./src/test/java/com/systemdesign/lld/shoppingcart/ShoppingCartTest.java), [`savedItems`](./src/test/java/com/systemdesign/lld/shoppingcart/ShoppingCartTest.java), [`expired`](./src/test/java/com/systemdesign/lld/shoppingcart/ShoppingCartTest.java), [`abandonedSession`](./src/test/java/com/systemdesign/lld/shoppingcart/ShoppingCartTest.java)
- **Concurrency**  [`cartRace`](./src/main/java/com/systemdesign/lld/shoppingcart/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`Cart.java`](./src/main/java/com/systemdesign/lld/shoppingcart/Cart.java)
- [`ShoppingCartDemo.java`](./src/main/java/com/systemdesign/lld/shoppingcart/ShoppingCartDemo.java)
- [`ShoppingCartService.java`](./src/main/java/com/systemdesign/lld/shoppingcart/ShoppingCartService.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/shoppingcart/concurrency/ConcurrencyDemo.java)

**enums**

- [`CartStatus.java`](./src/main/java/com/systemdesign/lld/shoppingcart/enums/CartStatus.java)
- [`DiscountType.java`](./src/main/java/com/systemdesign/lld/shoppingcart/enums/DiscountType.java)
- [`ProductCategory.java`](./src/main/java/com/systemdesign/lld/shoppingcart/enums/ProductCategory.java)

**exceptions**

- [`CartException.java`](./src/main/java/com/systemdesign/lld/shoppingcart/exceptions/CartException.java)

**models**

- [`CartItem.java`](./src/main/java/com/systemdesign/lld/shoppingcart/models/CartItem.java)
- [`Customer.java`](./src/main/java/com/systemdesign/lld/shoppingcart/models/Customer.java)
- [`Product.java`](./src/main/java/com/systemdesign/lld/shoppingcart/models/Product.java)

**observers**

- [`AbandonedCartAlertObserver.java`](./src/main/java/com/systemdesign/lld/shoppingcart/observers/AbandonedCartAlertObserver.java)
- [`CartEventLogger.java`](./src/main/java/com/systemdesign/lld/shoppingcart/observers/CartEventLogger.java)
- [`CartObserver.java`](./src/main/java/com/systemdesign/lld/shoppingcart/observers/CartObserver.java)

**strategies**

- [`BuyXGetYFreeStrategy.java`](./src/main/java/com/systemdesign/lld/shoppingcart/strategies/BuyXGetYFreeStrategy.java)
- [`DiscountStrategy.java`](./src/main/java/com/systemdesign/lld/shoppingcart/strategies/DiscountStrategy.java)
- [`FlatAmountDiscountStrategy.java`](./src/main/java/com/systemdesign/lld/shoppingcart/strategies/FlatAmountDiscountStrategy.java)
- [`PercentageDiscountStrategy.java`](./src/main/java/com/systemdesign/lld/shoppingcart/strategies/PercentageDiscountStrategy.java)

**tests**

- [`ShoppingCartTest.java`](./src/test/java/com/systemdesign/lld/shoppingcart/ShoppingCartTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.shoppingcart.ShoppingCartTest
java -cp out com.systemdesign.lld.shoppingcart.ShoppingCartDemo
java -cp out com.systemdesign.lld.shoppingcart.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] quantityAndDiscount
  [PASS] priceIntegrity
  [PASS] immutableBasket
  [PASS] savedItems
  [PASS] expired
  [PASS] cartRace
  [PASS] abandonedSession
Results: 7 passed, 0 failed
Total after coupons = 250
Verified cartRace
```
