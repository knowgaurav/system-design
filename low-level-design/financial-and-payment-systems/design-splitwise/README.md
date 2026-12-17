# Design Splitwise

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Split Strategy`, `Balance sheet`, `Debt simplification`

`SplitwiseService` selects a `SplitStrategy` to turn an expense into individual shares. `BalanceSheet` tracks what each user owes another. Settlement reduces those obligations.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-splitwise#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  A pays 90 for A, B and C equally. Each share is 30. B and C each owe A 30, while A’s own share creates no debt.

**Trace the demo** · [SplitwiseDemo](./src/main/java/com/systemdesign/lld/splitwise/SplitwiseDemo.java)

Alice pays 300 for dinner. Her own share is 100, so Bob and Charlie each owe her 100. The net credit to Alice is 200.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **What must every split satisfy?** | Exact amounts must total the expense, percentages must total 100 and equal shares must account for any rounding remainder. Validate before updating balances. |
| **How does debt simplification work?** | If A owes B 10 and B owes C 10, A can pay C 10 directly. Each person’s net balance stays the same even though the payment path changes. |
| **How do you prevent a partial expense?** | Record the expense and all affected balance changes atomically. A settlement racing with it must see either the previous balances or the complete update. |
| **What if a recurring bill is denominated in another currency?** | Convert once for the occurrence, round to minor units and allocate the remainder consistently. Record the occurrence so a repeated scheduler run cannot post it twice. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class SplitType {
        <<enumeration>>
        EQUAL
        EXACT
        PERCENTAGE
    }

    class InvalidSplitException {
        +InvalidSplitException(String message)
    }

    class UserNotFoundException {
        +UserNotFoundException(String message)
    }

    class GroupNotFoundException {
        +GroupNotFoundException(String message)
    }

    class User {
        -String id
        -String name
        -String email
        -String phone
    }

    class Split {
        -String userId
        -double amount
    }

    class EqualSplit {
        +EqualSplit(String userId)
    }

    class ExactSplit {
        +ExactSplit(String userId, double amount)
    }

    class PercentageSplit {
        -double percentage
        +PercentageSplit(String userId, double percentage)
    }

    class Expense {
        -String id
        -double amount
        -String description
        -String paidByUserId
        -SplitType splitType
        -List~Split~ splits
        -String groupId
        -timestamp createdAt
    }

    class Group {
        -String id
        -String name
        -List~String~ memberIds
        -List~String~ expenseIds
        +addMember(String userId)
        +addExpense(String expenseId)
    }

    class SplitStrategy {
        <<interface>>
        +validate(List~Split~ splits, double totalAmount)
        +calculateSplits(List~Split~ splits, double totalAmount)
    }

    class ExpenseObserver {
        <<interface>>
        +onExpenseAdded(Expense expense)
        +onSettlement(String from, String to, double amount)
    }

    class EqualSplitStrategy {
        +validate(List~Split~ splits, double totalAmount)
        +calculateSplits(List~Split~ splits, double totalAmount)
    }

    class ExactSplitStrategy {
        +validate(List~Split~ splits, double totalAmount)
        +calculateSplits(List~Split~ splits, double totalAmount)
    }

    class PercentageSplitStrategy {
        +validate(List~Split~ splits, double totalAmount)
        +calculateSplits(List~Split~ splits, double totalAmount)
    }

    class EmailNotificationObserver {
        +onExpenseAdded(Expense expense)
        +onSettlement(String from, String to, double amount)
    }

    class BalanceSheet {
        -Map#60;String, Map#60;String, double#62;#62; balances
        +updateBalance(String from, String to, double amount)
        +settleUp(String from, String to, double amount)
        +getBalance(String user1, String user2) double
        +getBalancesForUser(String userId) Map~String, double~
    }

    class SplitwiseService {
        -SplitwiseService instance
        -Map~String, User~ users
        -Map~String, Group~ groups
        -Map~String, Expense~ expenses
        -Map~SplitType, SplitStrategy~ strategies
        -BalanceSheet balanceSheet
        +getInstance() SplitwiseService
        +addExpense(...) Expense
        +settleUp(String from, String to, double amount)
    }

    Split <|-- EqualSplit
    Split <|-- ExactSplit
    Split <|-- PercentageSplit
    SplitStrategy <|.. EqualSplitStrategy
    SplitStrategy <|.. ExactSplitStrategy
    SplitStrategy <|.. PercentageSplitStrategy
    ExpenseObserver <|.. EmailNotificationObserver
    Expense --> SplitType : uses
    Expense *-- Split : contains
    SplitwiseService *-- BalanceSheet : owns
    Expense --> User : paid by
    Group --> User : members
    Group --> Expense : tracks
    SplitwiseService --> User : manages
    SplitwiseService --> Group : manages
    SplitwiseService --> Expense : creates
    SplitwiseService --> SplitStrategy : delegates to
    SplitwiseService --> ExpenseObserver : notifies
    SplitStrategy --> InvalidSplitException : throws
    SplitwiseService --> UserNotFoundException : throws
    SplitwiseService --> GroupNotFoundException : throws
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Compute equal shares | $O(P)$ | $O(P)$ | Produce one share for each of P participants. |
| Read a pair balance | $O(1)$ | $O(1)$ | Expected lookup in the nested user maps. |

---

## Project Layout

```text
design-splitwise/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/splitwise/
    │   ├── entities/
    │   │   ├── EqualSplit.java                 # Participant in an equal division
    │   │   ├── ExactSplit.java                 # Participant with a fixed amount
    │   │   ├── Expense.java                    # id, amount, description, paidByUserId
    │   │   ├── Group.java                      # addMember(), addExpense()
    │   │   ├── PercentageSplit.java            # Participant with a percentage share
    │   │   ├── Split.java                      # userId, amount
    │   │   └── User.java                       # id, name, email, phone
    │   ├── enums/
    │   │   └── SplitType.java                  # EQUAL, EXACT, PERCENTAGE
    │   ├── exceptions/
    │   │   ├── GroupNotFoundException.java     # Unknown expense group
    │   │   ├── InvalidSplitException.java      # Invalid share allocation
    │   │   └── UserNotFoundException.java      # Unknown participant
    │   ├── observer/
    │   │   └── EmailNotificationObserver.java  # onExpenseAdded(), onSettlement()
    │   ├── strategy/
    │   │   ├── EqualSplitStrategy.java         # validate(), calculateSplits()
    │   │   ├── ExactSplitStrategy.java         # validate(), calculateSplits()
    │   │   ├── ExpenseObserver.java            # onExpenseAdded(), onSettlement()
    │   │   ├── PercentageSplitStrategy.java    # validate(), calculateSplits()
    │   │   └── SplitStrategy.java              # validate(), calculateSplits()
    │   ├── BalanceSheet.java                   # updateBalance()
    │   ├── SplitwiseDemo.java                  # Run the course scenarios
    │   └── SplitwiseService.java               # addUser(), createGroup()
    └── test/java/com/systemdesign/lld/splitwise/
        └── SplitwiseTest.java                  # Equal sharing and conservation
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `entities` | [EqualSplit.java](./src/main/java/com/systemdesign/lld/splitwise/entities/EqualSplit.java) · [ExactSplit.java](./src/main/java/com/systemdesign/lld/splitwise/entities/ExactSplit.java) · [Expense.java](./src/main/java/com/systemdesign/lld/splitwise/entities/Expense.java) · [Group.java](./src/main/java/com/systemdesign/lld/splitwise/entities/Group.java) · [PercentageSplit.java](./src/main/java/com/systemdesign/lld/splitwise/entities/PercentageSplit.java) · [Split.java](./src/main/java/com/systemdesign/lld/splitwise/entities/Split.java) · [User.java](./src/main/java/com/systemdesign/lld/splitwise/entities/User.java) |
| `enums` | [SplitType.java](./src/main/java/com/systemdesign/lld/splitwise/enums/SplitType.java) |
| `exceptions` | [GroupNotFoundException.java](./src/main/java/com/systemdesign/lld/splitwise/exceptions/GroupNotFoundException.java) · [InvalidSplitException.java](./src/main/java/com/systemdesign/lld/splitwise/exceptions/InvalidSplitException.java) · [UserNotFoundException.java](./src/main/java/com/systemdesign/lld/splitwise/exceptions/UserNotFoundException.java) |
| `observer` | [EmailNotificationObserver.java](./src/main/java/com/systemdesign/lld/splitwise/observer/EmailNotificationObserver.java) |
| `strategy` | [EqualSplitStrategy.java](./src/main/java/com/systemdesign/lld/splitwise/strategy/EqualSplitStrategy.java) · [ExactSplitStrategy.java](./src/main/java/com/systemdesign/lld/splitwise/strategy/ExactSplitStrategy.java) · [ExpenseObserver.java](./src/main/java/com/systemdesign/lld/splitwise/strategy/ExpenseObserver.java) · [PercentageSplitStrategy.java](./src/main/java/com/systemdesign/lld/splitwise/strategy/PercentageSplitStrategy.java) · [SplitStrategy.java](./src/main/java/com/systemdesign/lld/splitwise/strategy/SplitStrategy.java) |
| Main | [BalanceSheet.java](./src/main/java/com/systemdesign/lld/splitwise/BalanceSheet.java) · [SplitwiseDemo.java](./src/main/java/com/systemdesign/lld/splitwise/SplitwiseDemo.java) · [SplitwiseService.java](./src/main/java/com/systemdesign/lld/splitwise/SplitwiseService.java) |
| Local test | [SplitwiseTest.java](./src/test/java/com/systemdesign/lld/splitwise/SplitwiseTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-splitwise#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-splitwise#5-run-and-test)

From this folder, run the local check for **equal sharing and conservation** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.splitwise.SplitwiseTest
java -cp "$classes" com.systemdesign.lld.splitwise.SplitwiseDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Equal sharing and conservation

===== SCENARIO 1: Equal Split =====
[Email to u1] New expense 'Dinner': you paid $300.00
[Email to u2] New expense 'Dinner': your share is $100.00
[Email to u3] New expense 'Dinner': your share is $100.00

Balances after dinner:
  Bob owes Alice: $100.00
  Charlie owes Alice: $100.00

===== SCENARIO 2: Exact Split =====
[Email to u1] New expense 'Hotel': your share is $100.00
[Email to u2] New expense 'Hotel': you paid $500.00
[Email to u3] New expense 'Hotel': your share is $200.00

Balances after hotel:
  Alice owes Bob: $0.00
  Charlie owes Bob: $200.00

===== SCENARIO 3: Percentage Split =====
[Email to u1] New expense 'Activities': your share is $200.00
[Email to u2] New expense 'Activities': your share is $100.00
[Email to u3] New expense 'Activities': you paid $400.00

Balances after activities:
  Alice owes Charlie: $100.00
  Bob owes Charlie: $-100.00

===== SCENARIO 4: Settlement =====
Alice settles $50 with Charlie...
[Email to u1] You paid u3 $50.00
[Email to u3] u1 paid you $50.00
  Alice owes Charlie after settlement: $50.00

===== FINAL BALANCES =====
Alice's balances:
  Owes Charlie: $50.00
Bob's balances:
  Owed by Charlie: $100.00
Charlie's balances:
  Owed by Alice: $50.00
  Owes Bob: $100.00
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-splitwise#6-concurrency-and-thread-safety)

Individual balance updates are synchronized. Recording an expense touches several participants. Preserve the equal and opposite changes even when a settlement runs at the same time.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
public synchronized void updateBalance(String fromUserId, String toUserId, double amount) {

    balances.computeIfAbsent(fromUserId, k -> new ConcurrentHashMap<>())
            .merge(toUserId, amount, Double::sum);
    balances.computeIfAbsent(toUserId, k -> new ConcurrentHashMap<>())
            .merge(fromUserId, -amount, Double::sum);
}
```

```java
public synchronized void settleUp(String fromUserId, String toUserId, double amount) {

    updateBalance(fromUserId, toUserId, -amount);
}
```

```java
public Map<String, Double> getBalancesForUser(String userId) {
    ConcurrentHashMap<String, Double> userBalances = balances.get(userId);
    if (userBalances == null) return new HashMap<>();
    return new HashMap<>(userBalances);
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-splitwise#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Debt Simplification (Minimize Cash Flow)</summary>

```java
class DebtSimplifier {

    public List<Transaction> simplify(Map<String, Double> netBalances) {
        PriorityQueue<Map.Entry<String, Double>> debtors =
            new PriorityQueue<>((a, b) -> Double.compare(a.getValue(), b.getValue()));
        PriorityQueue<Map.Entry<String, Double>> creditors =
            new PriorityQueue<>((a, b) -> Double.compare(b.getValue(), a.getValue()));

        return new ArrayList<>();
    }
}
```

</details>

<details>
<summary>Multi-Currency Expenses</summary>

```java
class CurrencyConverter {
    private final Map<String, Double> ratesToBase;

    public double toBase(double amount, String currency) {
        return amount * ratesToBase.getOrDefault(currency, 1.0);
    }
}
```

</details>

<details>
<summary>Recurring Expenses</summary>

```java
class RecurringExpense {
    private final double amount;
    private final String paidByUserId;
    private final SplitType splitType;
    private final List<Split> splits;
    private final String groupId;
    private LocalDate nextRun;
    private final Period cadence;

    public boolean isDue(LocalDate today) {
        return !today.isBefore(nextRun);
    }
}
```

</details>
