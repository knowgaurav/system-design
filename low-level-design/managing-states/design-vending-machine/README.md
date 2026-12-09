# Design Vending Machine

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Transaction state, refunds

Stock products, select one item, accumulate credit and return the product with change. Prices and payments use cents.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class VendingMachineDemo {
        +main()
    }
    class VendingMachine {
        +stock()
        +select()
        +insert()
        +dispense()
    }
    class Inventory {
        +refill()
        +items()
    }
    class Item
    class Coin
    class Purchase
    class ItemSelectedState {
        +phase()
    }
    class IdleState {
        +phase()
    }
    VendingMachineDemo ..> VendingMachine
    VendingMachineDemo ..> Inventory
    VendingMachineDemo ..> Item
    VendingMachineDemo ..> Coin
    VendingMachine ..> Coin
    VendingMachine ..> Purchase
    VendingMachine ..> ItemSelectedState
    VendingMachine ..> IdleState
    Inventory ..> VendingMachine
    Inventory ..> Item
```

### Rules and scope

Only one selection can be active. Underpayment keeps the credit available. Cancellation clears both the selection and the balance, so a second cancellation refunds zero.

## Complexity and Trade-offs

Slot lookup takes expected O(1) time. The basic operation returns a change amount. The coin dispenser checks available denominations before completing a sale.

## Extensions

Card authorization, bounded coin change, low-stock events and refill tracking.

The optional coin drawer uses bounded subset sums. For C physical coins and change A it takes O(C × A) time and O(A) storage. The basic dispense method retains amount-only change.

## Concurrency and Thread Safety

The machine locks selection, payment and stock mutation together. An unsuccessful change search leaves both credit and stock available for cancellation.

## Test Coverage

- **Behavior**  [`changeAndStock`](./src/test/java/com/systemdesign/lld/vendingmachine/VendingMachineTest.java), [`refundOnce`](./src/test/java/com/systemdesign/lld/vendingmachine/VendingMachineTest.java), [`selectionIsExclusive`](./src/test/java/com/systemdesign/lld/vendingmachine/VendingMachineTest.java), [`limitedDrawer`](./src/test/java/com/systemdesign/lld/vendingmachine/VendingMachineTest.java), [`cardDecline`](./src/test/java/com/systemdesign/lld/vendingmachine/VendingMachineTest.java)
- **Concurrency**  [`concurrentSale`](./src/main/java/com/systemdesign/lld/vendingmachine/concurrency/ConcurrencyDemo.java)

The course tree labels one directory `enum`. Its Java package is `enums` because `enum` is a keyword. IDEs that infer package names from directories may flag the mismatch. The commands below compile the files explicitly.

## Project Layout

**Entry points**

- [`VendingMachine.java`](./src/main/java/com/systemdesign/lld/vendingmachine/VendingMachine.java)
- [`VendingMachineDemo.java`](./src/main/java/com/systemdesign/lld/vendingmachine/VendingMachineDemo.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/vendingmachine/concurrency/ConcurrencyDemo.java)

**entities**

- [`Inventory.java`](./src/main/java/com/systemdesign/lld/vendingmachine/entities/Inventory.java)
- [`Item.java`](./src/main/java/com/systemdesign/lld/vendingmachine/entities/Item.java)

**enum**

- [`Coin.java`](./src/main/java/com/systemdesign/lld/vendingmachine/enum/Coin.java)

**extensions**

- [`CardPolicy.java`](./src/main/java/com/systemdesign/lld/vendingmachine/extensions/CardPolicy.java)
- [`CoinDrawer.java`](./src/main/java/com/systemdesign/lld/vendingmachine/extensions/CoinDrawer.java)
- [`Purchase.java`](./src/main/java/com/systemdesign/lld/vendingmachine/extensions/Purchase.java)
- [`SaleState.java`](./src/main/java/com/systemdesign/lld/vendingmachine/extensions/SaleState.java)

**states**

- [`DispensingState.java`](./src/main/java/com/systemdesign/lld/vendingmachine/states/DispensingState.java)
- [`HasMoneyState.java`](./src/main/java/com/systemdesign/lld/vendingmachine/states/HasMoneyState.java)
- [`IdleState.java`](./src/main/java/com/systemdesign/lld/vendingmachine/states/IdleState.java)
- [`ItemSelectedState.java`](./src/main/java/com/systemdesign/lld/vendingmachine/states/ItemSelectedState.java)
- [`VendingMachineState.java`](./src/main/java/com/systemdesign/lld/vendingmachine/states/VendingMachineState.java)

**tests**

- [`VendingMachineTest.java`](./src/test/java/com/systemdesign/lld/vendingmachine/VendingMachineTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.vendingmachine.VendingMachineTest
java -cp out com.systemdesign.lld.vendingmachine.VendingMachineDemo
java -cp out com.systemdesign.lld.vendingmachine.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] changeAndStock
  [PASS] refundOnce
  [PASS] selectionIsExclusive
  [PASS] limitedDrawer
  [PASS] cardDecline
  [PASS] concurrentSale
Results: 6 passed, 0 failed
Coins returned = {3=2}
Purchase[product=Nuts, change=0]
Restock = [Nuts]
Purchase[product=Mint, change=0]
Verified concurrentSale
```
