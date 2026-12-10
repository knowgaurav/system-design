# Design Coffee Vending Machine

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Recipe composition, stock validation

Choose a named recipe, verify payment and consume all required ingredients in one operation.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class CoffeeVendingMachineDemo {
        +main()
    }
    class CoffeeVendingMachine {
        +add()
        +refill()
        +remaining()
        +brew()
    }
    class CoffeeFactory {
        +espresso()
        +latte()
        +create()
    }
    class Recipe
    class SelectingState {
        +name()
        +allows()
    }
    class ReadyState {
        +name()
        +allows()
    }
    class ToppingType
    class CoffeeType
    CoffeeVendingMachineDemo ..> CoffeeVendingMachine
    CoffeeVendingMachineDemo ..> CoffeeFactory
    CoffeeVendingMachineDemo ..> Recipe
    CoffeeVendingMachineDemo ..> ToppingType
    CoffeeVendingMachineDemo ..> CoffeeType
    CoffeeVendingMachine ..> Recipe
    CoffeeVendingMachine ..> SelectingState
    CoffeeVendingMachine ..> ReadyState
    CoffeeFactory ..> Recipe
    CoffeeFactory ..> ToppingType
    CoffeeFactory ..> CoffeeType
    SelectingState ..> ReadyState
    ReadyState ..> SelectingState
```

### Rules and scope

Prices use cents. Each recipe maps ingredients to positive units. A failed payment or shortage leaves every ingredient untouched.

## Complexity and Trade-offs

Two passes over K ingredients cost O(K). Holding the machine lock across both passes prevents a competing brew from consuming checked stock.

## Extensions

Drink customization, card payments, maintenance lockout and ingredient thresholds.

The topping recipe merges quantities before any stock changes. Threshold checks use the configured ingredients only. Live alerts cost O(K) per scan of K thresholds.

## Concurrency and Thread Safety

A synchronized brew checks availability, authorizes the price and consumes ingredients. Restocks cannot interleave with consumption. Authorization callbacks must be short and non-reentrant.

## Test Coverage

- **Behavior**  [`atomicBrew`](./src/test/java/com/systemdesign/lld/coffee/CoffeeMachineTest.java), [`badRecipe`](./src/test/java/com/systemdesign/lld/coffee/CoffeeMachineTest.java), [`sharedIngredients`](./src/test/java/com/systemdesign/lld/coffee/CoffeeMachineTest.java), [`maintenanceAndAuthorization`](./src/test/java/com/systemdesign/lld/coffee/CoffeeMachineTest.java), [`extraShot`](./src/test/java/com/systemdesign/lld/coffee/CoffeeMachineTest.java), [`decoratedDrinkConsumesStock`](./src/test/java/com/systemdesign/lld/coffee/CoffeeMachineTest.java), [`reentrantPayment`](./src/test/java/com/systemdesign/lld/coffee/CoffeeMachineTest.java)
- **Concurrency**  [`stockRace`](./src/main/java/com/systemdesign/lld/coffee/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`CoffeeVendingMachine.java`](./src/main/java/com/systemdesign/lld/coffee/CoffeeVendingMachine.java)
- [`CoffeeVendingMachineDemo.java`](./src/main/java/com/systemdesign/lld/coffee/CoffeeVendingMachineDemo.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/coffee/concurrency/ConcurrencyDemo.java)

**decorator**

- [`CaramelSyrupDecorator.java`](./src/main/java/com/systemdesign/lld/coffee/decorator/CaramelSyrupDecorator.java)
- [`CoffeeDecorator.java`](./src/main/java/com/systemdesign/lld/coffee/decorator/CoffeeDecorator.java)
- [`ExtraSugarDecorator.java`](./src/main/java/com/systemdesign/lld/coffee/decorator/ExtraSugarDecorator.java)

**enums**

- [`CoffeeType.java`](./src/main/java/com/systemdesign/lld/coffee/enums/CoffeeType.java)
- [`Ingredient.java`](./src/main/java/com/systemdesign/lld/coffee/enums/Ingredient.java)
- [`ToppingType.java`](./src/main/java/com/systemdesign/lld/coffee/enums/ToppingType.java)

**extensions**

- [`Drink.java`](./src/main/java/com/systemdesign/lld/coffee/extensions/Drink.java)
- [`MachineState.java`](./src/main/java/com/systemdesign/lld/coffee/extensions/MachineState.java)
- [`Pricing.java`](./src/main/java/com/systemdesign/lld/coffee/extensions/Pricing.java)
- [`Recipe.java`](./src/main/java/com/systemdesign/lld/coffee/extensions/Recipe.java)

**factory**

- [`CoffeeFactory.java`](./src/main/java/com/systemdesign/lld/coffee/factory/CoffeeFactory.java)

**singleton**

- [`Inventory.java`](./src/main/java/com/systemdesign/lld/coffee/singleton/Inventory.java)

**states**

- [`PaidState.java`](./src/main/java/com/systemdesign/lld/coffee/states/PaidState.java)
- [`ReadyState.java`](./src/main/java/com/systemdesign/lld/coffee/states/ReadyState.java)
- [`SelectingState.java`](./src/main/java/com/systemdesign/lld/coffee/states/SelectingState.java)
- [`VendingMachineState.java`](./src/main/java/com/systemdesign/lld/coffee/states/VendingMachineState.java)

**templatemethod**

- [`Cappuccino.java`](./src/main/java/com/systemdesign/lld/coffee/templatemethod/Cappuccino.java)
- [`Coffee.java`](./src/main/java/com/systemdesign/lld/coffee/templatemethod/Coffee.java)
- [`Espresso.java`](./src/main/java/com/systemdesign/lld/coffee/templatemethod/Espresso.java)
- [`Latte.java`](./src/main/java/com/systemdesign/lld/coffee/templatemethod/Latte.java)

**tests**

- [`CoffeeMachineTest.java`](./src/test/java/com/systemdesign/lld/coffee/CoffeeMachineTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.coffee.CoffeeMachineTest
java -cp out com.systemdesign.lld.coffee.CoffeeVendingMachineDemo
java -cp out com.systemdesign.lld.coffee.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] atomicBrew
  [PASS] badRecipe
  [PASS] sharedIngredients
  [PASS] maintenanceAndAuthorization
  [PASS] extraShot
  [PASS] stockRace
  [PASS] decoratedDrinkConsumesStock
  [PASS] reentrantPayment
Results: 8 passed, 0 failed
Paid = 80
Refill = [coffee]
Espresso + Milk + Caramel {beans=8, caramel=1, milk=100, water=30}
Verified stockRace
```
