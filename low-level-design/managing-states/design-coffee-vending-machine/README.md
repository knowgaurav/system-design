# Design Coffee Vending Machine

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Factory`, `Decorator`, `Template Method`, `State`

`CoffeeFactory` creates a base `Coffee`. A `CoffeeDecorator` adds ingredients and price. `CoffeeVendingMachine` coordinates payment, inventory and dispensing through its current state.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-coffee-vending-machine#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  Start with a latte and add caramel. Compute the combined recipe and price first. A shortage of caramel must leave the milk and beans available for another drink.

**Trace the demo** · [CoffeeVendingMachineDemo](./src/main/java/com/systemdesign/lld/coffee/CoffeeVendingMachineDemo.java)

Trace the caramel latte through the normal latte preparation and the syrup step. After an admin reset, a previously selected espresso can no longer be dispensed without a new selection and payment.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why separate the factory and decorators?** | The factory selects a drink family. Wrappers combine optional toppings without a new class for every possible pair. |
| **What does the template method fix?** | `Coffee.prepare` keeps preparation steps in order while each drink supplies its own recipe and condiment behavior. |
| **How can two paid orders compete for the last milk?** | Treat checking and deducting the complete recipe as one `Inventory` operation. A refill must coordinate with the same counts. |
| **Can maintenance begin during card authorization?** | Define the order of admission and maintenance explicitly. Once a sale is admitted, resolve its payment and inventory outcome before serving the next request. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class CoffeeType {
        <<enumeration>>
        ESPRESSO
        LATTE
        CAPPUCCINO
    }

    class Ingredient {
        <<enumeration>>
        COFFEE_BEANS
        MILK
        SUGAR
        WATER
        CARAMEL_SYRUP
    }

    class ToppingType {
        <<enumeration>>
        EXTRA_SUGAR
        CARAMEL_SYRUP
    }

    class Coffee {
        <<abstract>>
        #String coffeeType
        +getCoffeeType() String
        +prepare() void
        #addCondiments() void
        +getPrice() int
        +getRecipe() Map~Ingredient, Integer~
    }

    class Espresso {
        +addCondiments() void
        +getPrice() int
        +getRecipe() Map~Ingredient, Integer~
    }

    class Latte {
        +addCondiments() void
        +getPrice() int
        +getRecipe() Map~Ingredient, Integer~
    }

    class Cappuccino {
        +addCondiments() void
        +getPrice() int
        +getRecipe() Map~Ingredient, Integer~
    }

    class CoffeeFactory {
        +createCoffee(CoffeeType type) Coffee
    }

    class CoffeeDecorator {
        <<abstract>>
        #Coffee decoratedCoffee
        +getPrice() int
        +getRecipe() Map~Ingredient, Integer~
        +prepare() void
    }

    class CaramelSyrupDecorator {
        +getCoffeeType() String
        +getPrice() int
        +prepare() void
    }

    class ExtraSugarDecorator {
        +getCoffeeType() String
        +getPrice() int
        +prepare() void
    }

    class VendingMachineState {
        <<interface>>
        +selectCoffee(CoffeeVendingMachine machine, Coffee coffee) void
        +insertMoney(CoffeeVendingMachine machine, int amount) void
        +dispenseCoffee(CoffeeVendingMachine machine) void
        +cancel(CoffeeVendingMachine machine) void
    }

    class ReadyState

    class SelectingState

    class PaidState

    class Inventory {
        -Inventory INSTANCE
        -Map~Ingredient, Integer~ stock
        +getInstance() Inventory
        +addStock(Ingredient ingredient, int quantity) void
        +hasIngredients(Map~Ingredient, Integer~ recipe) boolean
        +deductIngredients(Map~Ingredient, Integer~ recipe) void
        +printInventory() void
    }

    class CoffeeVendingMachine {
        -CoffeeVendingMachine INSTANCE
        -VendingMachineState state
        -Coffee selectedCoffee
        -int moneyInserted
        +getInstance() CoffeeVendingMachine
        +selectCoffee(CoffeeType type, List~ToppingType~ toppings) void
        +insertMoney(int amount) void
        +dispenseCoffee() void
        +cancel() void
        +reset() void
        +refill(Ingredient ingredient, int quantity) void
        +printInventory() void
        +resetMachine() void
    }

    Coffee <|-- Espresso
    Coffee <|-- Latte
    Coffee <|-- Cappuccino
    Coffee <|-- CoffeeDecorator
    CoffeeDecorator <|-- CaramelSyrupDecorator
    CoffeeDecorator <|-- ExtraSugarDecorator
    CoffeeDecorator o--> Coffee : wraps
    VendingMachineState <|.. ReadyState
    VendingMachineState <|.. SelectingState
    VendingMachineState <|.. PaidState
    CoffeeVendingMachine o--> VendingMachineState : current state
    CoffeeVendingMachine --> Coffee : selectedCoffee
    CoffeeVendingMachine ..> CoffeeFactory : uses
    CoffeeVendingMachine ..> CoffeeDecorator : applies toppings
    CoffeeVendingMachine ..> Inventory : checks and deducts
    CoffeeFactory ..> Coffee : creates
    ReadyState ..> CoffeeVendingMachine : updates
    SelectingState ..> CoffeeVendingMachine : updates
    PaidState ..> CoffeeVendingMachine : updates
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Build a drink | $O(T)$ | $O(T)$ | T topping wrappers around the base. |
| Validate stock | $O(I)$ | $O(1)$ | One lookup per distinct ingredient in an assembled recipe. |

---

## Project Layout

```text
design-coffee-vending-machine/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/coffee/
    │   ├── decorator/
    │   │   ├── CaramelSyrupDecorator.java  # CoffeeDecorator · prepare()
    │   │   ├── CoffeeDecorator.java        # addCondiments(), prepare()
    │   │   └── ExtraSugarDecorator.java    # CoffeeDecorator · prepare()
    │   ├── enums/
    │   │   ├── CoffeeType.java             # ESPRESSO, LATTE, CAPPUCCINO
    │   │   ├── Ingredient.java             # COFFEE_BEANS, MILK, SUGAR, WATER …
    │   │   └── ToppingType.java            # EXTRA_SUGAR, CARAMEL_SYRUP
    │   ├── factory/
    │   │   └── CoffeeFactory.java          # createCoffee()
    │   ├── singleton/
    │   │   └── Inventory.java              # addStock(), hasIngredients()
    │   ├── states/
    │   │   ├── PaidState.java              # selectCoffee(), insertMoney()
    │   │   ├── ReadyState.java             # selectCoffee(), insertMoney()
    │   │   ├── SelectingState.java         # selectCoffee(), insertMoney()
    │   │   └── VendingMachineState.java    # selectCoffee(), insertMoney()
    │   ├── templatemethod/
    │   │   ├── Cappuccino.java             # Coffee · addCondiments()
    │   │   ├── Coffee.java                 # prepare(), grindBeans()
    │   │   ├── Espresso.java               # Coffee · addCondiments()
    │   │   └── Latte.java                  # Coffee · addCondiments()
    │   ├── CoffeeVendingMachine.java       # selectCoffee(), insertMoney()
    │   └── CoffeeVendingMachineDemo.java   # Run the course scenarios
    └── test/java/com/systemdesign/lld/coffee/
        └── CoffeeMachineTest.java          # Espresso recipe and price
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `decorator` | [CaramelSyrupDecorator.java](./src/main/java/com/systemdesign/lld/coffee/decorator/CaramelSyrupDecorator.java) · [CoffeeDecorator.java](./src/main/java/com/systemdesign/lld/coffee/decorator/CoffeeDecorator.java) · [ExtraSugarDecorator.java](./src/main/java/com/systemdesign/lld/coffee/decorator/ExtraSugarDecorator.java) |
| `enums` | [CoffeeType.java](./src/main/java/com/systemdesign/lld/coffee/enums/CoffeeType.java) · [Ingredient.java](./src/main/java/com/systemdesign/lld/coffee/enums/Ingredient.java) · [ToppingType.java](./src/main/java/com/systemdesign/lld/coffee/enums/ToppingType.java) |
| `factory` | [CoffeeFactory.java](./src/main/java/com/systemdesign/lld/coffee/factory/CoffeeFactory.java) |
| `singleton` | [Inventory.java](./src/main/java/com/systemdesign/lld/coffee/singleton/Inventory.java) |
| `states` | [PaidState.java](./src/main/java/com/systemdesign/lld/coffee/states/PaidState.java) · [ReadyState.java](./src/main/java/com/systemdesign/lld/coffee/states/ReadyState.java) · [SelectingState.java](./src/main/java/com/systemdesign/lld/coffee/states/SelectingState.java) · [VendingMachineState.java](./src/main/java/com/systemdesign/lld/coffee/states/VendingMachineState.java) |
| `templatemethod` | [Cappuccino.java](./src/main/java/com/systemdesign/lld/coffee/templatemethod/Cappuccino.java) · [Coffee.java](./src/main/java/com/systemdesign/lld/coffee/templatemethod/Coffee.java) · [Espresso.java](./src/main/java/com/systemdesign/lld/coffee/templatemethod/Espresso.java) · [Latte.java](./src/main/java/com/systemdesign/lld/coffee/templatemethod/Latte.java) |
| Main | [CoffeeVendingMachine.java](./src/main/java/com/systemdesign/lld/coffee/CoffeeVendingMachine.java) · [CoffeeVendingMachineDemo.java](./src/main/java/com/systemdesign/lld/coffee/CoffeeVendingMachineDemo.java) |
| Local test | [CoffeeMachineTest.java](./src/test/java/com/systemdesign/lld/coffee/CoffeeMachineTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-coffee-vending-machine#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-coffee-vending-machine#5-run-and-test)

From this folder, run the local check for **espresso recipe and price** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.coffee.CoffeeMachineTest
java -cp "$classes" com.systemdesign.lld.coffee.CoffeeVendingMachineDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Espresso recipe and price

=== Initializing Vending Machine (admin restock) ===
--- Current Inventory ---
COFFEE_BEANS: 50
MILK: 200
SUGAR: 100
WATER: 500
CARAMEL_SYRUP: 50
-------------------------

--- SCENARIO 1: Buy a Latte (Success) ---
Latte selected. Price: 220
Inserted 200. Total: 200
Inserted 50. Total: 250

Preparing your Latte...
- Grinding fresh coffee beans.
- Brewing coffee with hot water.
- Adding steamed milk.
- Pouring into a cup.
Latte is ready!
Here's your change: 30
--- Current Inventory ---
COFFEE_BEANS: 43
MILK: 50
SUGAR: 100
WATER: 470
CARAMEL_SYRUP: 50
-------------------------

--- SCENARIO 2: Buy Espresso (Insufficient Funds & Cancel) ---
Espresso selected. Price: 150
Inserted 100. Total: 100
Please insert enough money first.
Transaction cancelled. Refunding 100
--- Current Inventory ---
COFFEE_BEANS: 43
MILK: 50
SUGAR: 100
WATER: 470
CARAMEL_SYRUP: 50
-------------------------

--- SCENARIO 3: Buy Cappuccino (Out of Milk) ---
Sorry, Cappuccino, Caramel Syrup, Extra Sugar is unavailable due to insufficient ingredients.

--- SCENARIO 4: Admin Refills Milk, Retry (Success) ---
--- Current Inventory ---
COFFEE_BEANS: 43
MILK: 250
SUGAR: 100
WATER: 470
CARAMEL_SYRUP: 50
-------------------------
Latte, Caramel Syrup selected. Price: 250
Inserted 250. Total: 250

Preparing your Latte...
- Grinding fresh coffee beans.
- Brewing coffee with hot water.
- Adding steamed milk.
- Pouring into a cup.
Latte is ready!
- Drizzling Caramel Syrup on top.
--- Current Inventory ---
COFFEE_BEANS: 36
MILK: 100
SUGAR: 100
WATER: 440
CARAMEL_SYRUP: 40
-------------------------

--- SCENARIO 5: Admin Reset ---
Espresso selected. Price: 150
Machine has been reset.
Please select and pay first.
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-coffee-vending-machine#6-concurrency-and-thread-safety)

`Inventory.deductIngredients` is synchronized. Check all ingredients before deducting any of them. Two simultaneous orders may both need the final serving of milk.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
public synchronized boolean deductIngredients(Map<Ingredient, Integer> recipe) {
    if (!hasIngredients(recipe)) {
        return false;
    }
    recipe.forEach((ingredient, quantity) ->
            stock.put(ingredient, stock.get(ingredient) - quantity));
    return true;
}
```

```java
public synchronized void insertMoney(int amount) { state.insertMoney(this, amount); }
public synchronized void dispenseCoffee() { state.dispenseCoffee(this); }
public synchronized void cancel() { state.cancel(this); }
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-coffee-vending-machine#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Cashless and Card Payment</summary>

```java
interface PaymentMethod {
    boolean authorize(int amount);
}

class CoinPayment implements PaymentMethod {
    public boolean authorize(int amount) {
        return true;
    }
}

class CardPayment implements PaymentMethod {
    private final String cardToken;
    CardPayment(String cardToken) { this.cardToken = cardToken; }

    public boolean authorize(int amount) {

        return PaymentGateway.charge(cardToken, amount);
    }
}
```

</details>

<details>
<summary>Maintenance and Low-Ingredient Alerts</summary>

```java
class InventoryMonitor {
    private final Map<Ingredient, Integer> thresholds;

    InventoryMonitor(Map<Ingredient, Integer> thresholds) {
        this.thresholds = thresholds;
    }

    void checkLevels(Map<Ingredient, Integer> stock) {
        thresholds.forEach((ingredient, min) -> {
            int level = stock.getOrDefault(ingredient, 0);
            if (level < min) {
                System.out.println("ALERT: " + ingredient + " low (" + level + " left). Refill needed.");
            }
        });
    }
}
```

</details>
