# Design Splitwise

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Net balances, greedy settlement

Record exact or equal expenses in cents and produce a payment plan that clears the group’s net balances.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class SplitwiseDemo {
        +main()
    }
    class BalanceSheet {
        +split()
        +expense()
        +balance()
        +settle()
    }
    class SplitwiseService {
        +observe()
        +create()
        +add()
    }
    class PercentageSplitStrategy {
        +shares()
    }
    class Expense
    class EmailNotificationObserver {
        +onEvent()
    }
    class ExactSplitStrategy {
        +shares()
    }
    class Transfer
    SplitwiseDemo ..> BalanceSheet
    SplitwiseDemo ..> PercentageSplitStrategy
    BalanceSheet ..> Transfer
    SplitwiseService ..> BalanceSheet
    SplitwiseService ..> PercentageSplitStrategy
    SplitwiseService ..> Expense
    SplitwiseService ..> ExactSplitStrategy
    PercentageSplitStrategy ..> ExactSplitStrategy
    EmailNotificationObserver ..> Expense
```

### Rules and scope

A positive balance is credit. The balance sheet assigns spare cents in participant order. The strategy API sorts member IDs first. Calculating a plan leaves the ledger unchanged until transfers are applied.

## Complexity and Trade-offs

Sorted members make the greedy plan reproducible in O(N log N) time. Pairing debtors with creditors clears balances without guaranteeing the fewest transfers.

## Extensions

Debt netting, equal, exact and percentage shares, currency conversion and recurring bills.

Currency conversion rounds once to the nearest minor unit. Percentage splits allocate spare cents in member order. Greedy settlement preserves net balances without guaranteeing a minimum number of transfers.

## Concurrency and Thread Safety

Expense posting and settlement lock the same balance sheet. A recurring expense advances its due date only after successful posting, which prevents two simultaneous polls from double charging.

## Test Coverage

- **Behavior**  [`remainder`](./src/test/java/com/systemdesign/lld/splitwise/SplitwiseTest.java), [`netting`](./src/test/java/com/systemdesign/lld/splitwise/SplitwiseTest.java), [`multiPartySettlement`](./src/test/java/com/systemdesign/lld/splitwise/SplitwiseTest.java), [`percentageRounding`](./src/test/java/com/systemdesign/lld/splitwise/SplitwiseTest.java), [`conversion`](./src/test/java/com/systemdesign/lld/splitwise/SplitwiseTest.java), [`groupLedgerAndReceipts`](./src/test/java/com/systemdesign/lld/splitwise/SplitwiseTest.java)
- **Concurrency**  [`recurringRace`](./src/main/java/com/systemdesign/lld/splitwise/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`BalanceSheet.java`](./src/main/java/com/systemdesign/lld/splitwise/BalanceSheet.java)
- [`SplitwiseDemo.java`](./src/main/java/com/systemdesign/lld/splitwise/SplitwiseDemo.java)
- [`SplitwiseService.java`](./src/main/java/com/systemdesign/lld/splitwise/SplitwiseService.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/splitwise/concurrency/ConcurrencyDemo.java)

**entities**

- [`EqualSplit.java`](./src/main/java/com/systemdesign/lld/splitwise/entities/EqualSplit.java)
- [`ExactSplit.java`](./src/main/java/com/systemdesign/lld/splitwise/entities/ExactSplit.java)
- [`Expense.java`](./src/main/java/com/systemdesign/lld/splitwise/entities/Expense.java)
- [`Group.java`](./src/main/java/com/systemdesign/lld/splitwise/entities/Group.java)
- [`PercentageSplit.java`](./src/main/java/com/systemdesign/lld/splitwise/entities/PercentageSplit.java)
- [`Split.java`](./src/main/java/com/systemdesign/lld/splitwise/entities/Split.java)
- [`User.java`](./src/main/java/com/systemdesign/lld/splitwise/entities/User.java)

**enums**

- [`SplitType.java`](./src/main/java/com/systemdesign/lld/splitwise/enums/SplitType.java)

**exceptions**

- [`GroupNotFoundException.java`](./src/main/java/com/systemdesign/lld/splitwise/exceptions/GroupNotFoundException.java)
- [`InvalidSplitException.java`](./src/main/java/com/systemdesign/lld/splitwise/exceptions/InvalidSplitException.java)
- [`UserNotFoundException.java`](./src/main/java/com/systemdesign/lld/splitwise/exceptions/UserNotFoundException.java)

**extensions**

- [`Recurring.java`](./src/main/java/com/systemdesign/lld/splitwise/extensions/Recurring.java)
- [`Transfer.java`](./src/main/java/com/systemdesign/lld/splitwise/extensions/Transfer.java)

**observer**

- [`EmailNotificationObserver.java`](./src/main/java/com/systemdesign/lld/splitwise/observer/EmailNotificationObserver.java)

**strategy**

- [`EqualSplitStrategy.java`](./src/main/java/com/systemdesign/lld/splitwise/strategy/EqualSplitStrategy.java)
- [`ExactSplitStrategy.java`](./src/main/java/com/systemdesign/lld/splitwise/strategy/ExactSplitStrategy.java)
- [`ExpenseObserver.java`](./src/main/java/com/systemdesign/lld/splitwise/strategy/ExpenseObserver.java)
- [`PercentageSplitStrategy.java`](./src/main/java/com/systemdesign/lld/splitwise/strategy/PercentageSplitStrategy.java)
- [`SplitStrategy.java`](./src/main/java/com/systemdesign/lld/splitwise/strategy/SplitStrategy.java)

**tests**

- [`SplitwiseTest.java`](./src/test/java/com/systemdesign/lld/splitwise/SplitwiseTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.splitwise.SplitwiseTest
java -cp out com.systemdesign.lld.splitwise.SplitwiseDemo
java -cp out com.systemdesign.lld.splitwise.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] remainder
  [PASS] netting
  [PASS] multiPartySettlement
  [PASS] percentageRounding
  [PASS] conversion
  [PASS] recurringRace
  [PASS] groupLedgerAndReceipts
Results: 7 passed, 0 failed
[Transfer[from=S, to=R, cents=200], Transfer[from=T, to=R, cents=200]]
{R=61, S=40}
Verified recurringRace
```
