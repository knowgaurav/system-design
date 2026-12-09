# Design Vending Machine

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `State`, `Inventory`, `Change calculation`

`VendingMachine` routes selection, payment, dispensing and refunds to `VendingMachineState`. `Inventory` owns the item counts. The state determines what a coin or cancellation means at that moment.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Class Diagram](https://algomaster.io/learn/low-level-design/design-vending-machine#3-3-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  An item costs 75 and the buyer inserts 100. Before releasing the item, verify that the machine can return 25 from its available coins.

**Trace the demo** · [VendingMachineDemo](./src/main/java/com/systemdesign/lld/vendingmachine/VendingMachineDemo.java)

The last purchase accepts 25 for water and returns 15 in change. Follow the selected item and the accumulated credit through the dispense transition.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why distinguish funded and dispensing states?** | A payment changes the credit. Dispensing commits the sale. A coin arriving during that step must never become an accidental payment for the next buyer. |
| **Is the total value of coins enough to guarantee change?** | No. Three ten-unit coins have value 30 but cannot return 25. Check the counts of each available denomination. |
| **How should cancellation behave?** | Return the current credit and reset the selection and credit together. A repeated cancellation must never pay the same credit twice. |
| **What changes for card payments?** | Authorization replaces coin accumulation. Deliver once on approval, leave inventory unchanged on decline and evaluate the low-stock threshold after a successful sale. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class Coin {
        <<enumeration>>
        PENNY
        NICKEL
        DIME
        QUARTER
        -int value
    }

    class Item {
        -String code
        -String name
        -int price
    }

    class Inventory {
        -Map~String, Item~ itemMap
        -Map~String, Integer~ stockMap
        +addItem(String code, Item item, int quantity) void
        +getItem(String code) Item
        +isAvailable(String code) boolean
        +reduceStock(String code) void
    }

    class VendingMachineState {
        <<abstract>>
        #VendingMachine machine
        +insertCoin(Coin coin) void
        +selectItem(String code) void
        +dispense() void
        +refund() void
    }

    class IdleState {
        +insertCoin(Coin coin) void
        +selectItem(String code) void
        +dispense() void
        +refund() void
    }

    class ItemSelectedState {
        +insertCoin(Coin coin) void
        +selectItem(String code) void
        +dispense() void
        +refund() void
    }

    class HasMoneyState {
        +insertCoin(Coin coin) void
        +selectItem(String code) void
        +dispense() void
        +refund() void
    }

    class DispensingState {
        +insertCoin(Coin coin) void
        +selectItem(String code) void
        +dispense() void
        +refund() void
    }

    class VendingMachine {
        -VendingMachine INSTANCE
        -Inventory inventory
        -VendingMachineState currentState
        -int balance
        -String selectedItemCode
        +getInstance() VendingMachine
        +insertCoin(Coin coin) void
        +addItem(String code, String name, int price, int quantity) Item
        +selectItem(String code) void
        +dispense() void
        +dispenseItem() void
        +refundBalance() void
        +reset() void
        +addBalance(int value) void
        +getSelectedItem() Item
        +setState(VendingMachineState state) void
    }

    VendingMachineState <|-- IdleState
    VendingMachineState <|-- ItemSelectedState
    VendingMachineState <|-- HasMoneyState
    VendingMachineState <|-- DispensingState
    VendingMachine *-- Inventory : inventory
    VendingMachine --> VendingMachineState : currentState
    VendingMachineState --> VendingMachine : machine
    Inventory o--> Item : items
    VendingMachine ..> Coin : uses
    VendingMachineState ..> Coin : uses
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Look up an item | $O(1)$ | $O(1)$ | Expected for inventory indexed by item ID. |
| Record one coin | $O(1)$ | $O(1)$ | A single credit update. |
| Store inventory | $O(I)$ | $O(I)$ | I distinct stocked items. |

---

## Project Layout

```text
design-vending-machine/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/vendingmachine/
    │   ├── entities/
    │   │   ├── Inventory.java            # addItem(), reduceStock()
    │   │   └── Item.java                 # code, name, price
    │   ├── enum/
    │   │   └── Coin.java                 # PENNY, NICKEL, DIME, QUARTER
    │   ├── states/
    │   │   ├── DispensingState.java      # insertCoin(), selectItem()
    │   │   ├── HasMoneyState.java        # insertCoin(), selectItem()
    │   │   ├── IdleState.java            # insertCoin(), selectItem()
    │   │   ├── ItemSelectedState.java    # insertCoin(), selectItem()
    │   │   └── VendingMachineState.java  # insertCoin(), selectItem()
    │   ├── VendingMachine.java           # insertCoin(), addItem()
    │   └── VendingMachineDemo.java       # Run the course scenarios
    └── test/java/com/systemdesign/lld/vendingmachine/
        └── VendingMachineTest.java       # Last item and empty stock
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `entities` | [Inventory.java](./src/main/java/com/systemdesign/lld/vendingmachine/entities/Inventory.java) · [Item.java](./src/main/java/com/systemdesign/lld/vendingmachine/entities/Item.java) |
| `enum` | [Coin.java](./src/main/java/com/systemdesign/lld/vendingmachine/enum/Coin.java) |
| `states` | [DispensingState.java](./src/main/java/com/systemdesign/lld/vendingmachine/states/DispensingState.java) · [HasMoneyState.java](./src/main/java/com/systemdesign/lld/vendingmachine/states/HasMoneyState.java) · [IdleState.java](./src/main/java/com/systemdesign/lld/vendingmachine/states/IdleState.java) · [ItemSelectedState.java](./src/main/java/com/systemdesign/lld/vendingmachine/states/ItemSelectedState.java) · [VendingMachineState.java](./src/main/java/com/systemdesign/lld/vendingmachine/states/VendingMachineState.java) |
| Main | [VendingMachine.java](./src/main/java/com/systemdesign/lld/vendingmachine/VendingMachine.java) · [VendingMachineDemo.java](./src/main/java/com/systemdesign/lld/vendingmachine/VendingMachineDemo.java) |
| Local test | [VendingMachineTest.java](./src/test/java/com/systemdesign/lld/vendingmachine/VendingMachineTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-vending-machine#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-vending-machine#5-run-and-test)

From this folder, run the local check for **last item and empty stock** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.vendingmachine.VendingMachineTest
java -cp "$classes" com.systemdesign.lld.vendingmachine.VendingMachineDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Last item and empty stock

--- Step 1: Select an item ---
Item selected: A1

--- Step 2: Insert coins ---
Coin Inserted: 10
Coin Inserted: 10
Coin Inserted: 5
Sufficient money received.

--- Step 3: Dispense item ---
Dispensed: Coke

--- Step 4: Select another item ---
Item selected: B1

--- Step 5: Insert more than needed ---
Coin Inserted: 25
Sufficient money received.

--- Step 6: Dispense and return change ---
Dispensed: Water
Returning change: 15
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-vending-machine#6-concurrency-and-thread-safety)

Two customers can see the last unit before either buys it. Check stock, decrement inventory and complete the state transition together. A refund must release any reserved stock once.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
class VendingMachine {
    private final Object lock = new Object();

    public void insertCoin(Coin coin) {
        synchronized (lock) {
            currentState.insertCoin(coin);
        }
    }

    public void dispense() {
        synchronized (lock) {
            currentState.dispense();
        }
    }
}
```

```java
public void addItem(String code, Item item, int quantity) {
    synchronized (lock) {
        itemMap.put(code, item);
        stockMap.merge(code, quantity, Integer::sum);
    }
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-vending-machine#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Cashless and Card Payment</summary>

```java
interface PaymentStrategy {
    int authorize(int amount);
}

class CardPaymentStrategy implements PaymentStrategy {
    private final String cardToken;

    public CardPaymentStrategy(String cardToken) {
        this.cardToken = cardToken;
    }

    @Override
    public int authorize(int amount) {

        return amount;
    }
}
```

</details>

<details>
<summary>Exact Change and Multi-Coin Change-Making</summary>

```java
class CoinInventory {
    private final Map<Coin, Integer> coins = new EnumMap<>(Coin.class);

    public Map<Coin, Integer> makeChange(int amount) {
        Map<Coin, Integer> result = new EnumMap<>(Coin.class);
        Coin[] order = {Coin.QUARTER, Coin.DIME, Coin.NICKEL, Coin.PENNY};
        for (Coin coin : order) {
            int needed = amount / coin.getValue();
            int use = Math.min(needed, coins.getOrDefault(coin, 0));
            if (use > 0) {
                result.put(coin, use);
                amount -= use * coin.getValue();
            }
        }
        return amount == 0 ? result : null;
    }
}
```

</details>

<details>
<summary>Restock and Low-Stock Alerts</summary>

```java
class Inventory {
    private int lowStockThreshold = 2;
    private final List<Consumer<String>> lowStockListeners = new ArrayList<>();

    public void addLowStockListener(Consumer<String> listener) {
        lowStockListeners.add(listener);
    }

    public void reduceStock(String code) {
        int updated = stockMap.get(code) - 1;
        stockMap.put(code, updated);
        if (updated <= lowStockThreshold) {
            lowStockListeners.forEach(l -> l.accept(code));
        }
    }
}
```

</details>
