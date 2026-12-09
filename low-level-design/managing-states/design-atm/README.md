# Design ATM

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `State`, `Chain of Responsibility`, `Account consistency`

`ATM` delegates session operations to `ATMStateHandler`. `BankService` owns account updates. `CashDispenser` delegates the requested amount through denomination handlers.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-atm#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  A customer requests 80. A handler can supply 50 and pass 30 onward. If the remaining notes cannot make 30, the operation must leave both the account and note inventory consistent.

**Trace the demo** · [ATMDemo](./src/main/java/com/systemdesign/lld/atm/ATMDemo.java)

A withdrawal of 170 uses one 100, one 50 and one 20. The account goes from 5,000 to 4,830. The demo’s deposit credits a different account.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why is a valid card insufficient for withdrawal?** | `CardInsertedState` permits authentication. `AuthenticatedState` enables account operations. Ejecting the card ends the session. |
| **Why lock the account separately from the ATM?** | Two terminals can debit the same account. The balance check and debit must be atomic at the shared account boundary. |
| **How does fast cash fit?** | A preset supplies an amount to the normal withdrawal path. It must still check authentication, available funds and dispensable notes. |
| **Should ejecting a card reset failed PIN attempts?** | A per-session counter alone allows repeated reinsertion. Keep the blocking decision with the bank so another terminal observes the same card status. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class TransactionType {
        <<enumeration>>
        WITHDRAWAL
        DEPOSIT
        BALANCE_INQUIRY
    }

    class ATMState {
        <<enumeration>>
        IDLE
        CARD_INSERTED
        AUTHENTICATED
    }

    class Denomination {
        <<enumeration>>
        HUNDRED
        FIFTY
        TWENTY
        TEN
        -int value
    }

    class ATMException {
        +ATMException(String message)
    }

    class Card {
        -String cardNumber
        -String pin
        -String accountNumber
    }

    class Account {
        -String accountNumber
        -double balance
        +debit(double amount)
        +credit(double amount)
    }

    class Transaction {
        -String id
        -TransactionType type
        -double amount
        -String accountNumber
        -String timestamp
    }

    class CashHandler {
        <<interface>>
        +setNextHandler(CashHandler handler)
        +dispense(int amount, Map~Denomination, int~ result)
    }

    class ATMStateHandler {
        <<interface>>
        +insertCard(ATM atm, Card card)
        +authenticate(ATM atm, String pin)
        +withdraw(ATM atm, double amount)
        +deposit(ATM atm, double amount)
        +checkBalance(ATM atm) double
        +ejectCard(ATM atm)
    }

    class DenominationHandler {
        -Denomination denomination
        -int count
        -CashHandler nextHandler
        +dispense(int amount, Map~Denomination, int~ result)
    }

    class IdleState {
        +insertCard(ATM atm, Card card)
    }

    class CardInsertedState {
        +authenticate(ATM atm, String pin)
        +ejectCard(ATM atm)
    }

    class AuthenticatedState {
        +withdraw(ATM atm, double amount)
        +deposit(ATM atm, double amount)
        +checkBalance(ATM atm) double
        +ejectCard(ATM atm)
    }

    class CashDispenser {
        -Map~Denomination, DenominationHandler~ denominationHandlers
        -CashHandler chainHead
        +canDispense(int amount) boolean
        +dispense(int amount) Map~Denomination, int~
        +addCash(Denomination denomination, int count)
    }

    class BankService {
        -Map~String, Account~ accounts
        -Map~String, Card~ cards
        -Map~String, Transaction[]~ transactionHistory
        +authenticate(String cardNumber, String pin) Account
        +debit(String accountNumber, double amount)
        +credit(String accountNumber, double amount)
        +recordTransaction(TransactionType type, double amount, String accountNumber) Transaction
        +getTransactionHistory(String accountNumber) Transaction[]
    }

    class ATM {
        -ATM instance
        -ATMState currentState
        -BankService bankService
        -CashDispenser cashDispenser
        -Card currentCard
        -Account currentAccount
        +insertCard(Card card)
        +authenticate(String pin)
        +withdraw(double amount)
        +deposit(double amount)
        +checkBalance() double
        +ejectCard()
    }

    Transaction --> TransactionType : has
    DenominationHandler --> Denomination : handles
    ATM --> ATMState : tracks
    CashHandler <|.. DenominationHandler
    ATMStateHandler <|.. IdleState
    ATMStateHandler <|.. CardInsertedState
    ATMStateHandler <|.. AuthenticatedState
    CashDispenser *-- DenominationHandler : contains
    BankService *-- Account : manages
    BankService *-- Card : validates
    BankService *-- Transaction : records
    ATM *-- CashDispenser : owns
    ATM --> BankService : uses
    ATM --> ATMStateHandler : delegates to
    ATM --> ATMException : throws
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Check the session state | $O(1)$ | $O(1)$ | Dispatch to the current handler. |
| Walk the note chain | $O(D)$ | $O(D)$ | D denominations with one result count per denomination. |

---

## Project Layout

```text
design-atm/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/atm/
    │   ├── core/
    │   │   ├── ATM.java                  # Current session and state transitions
    │   │   ├── BankService.java          # Account and card lookup
    │   │   └── CashDispenser.java        # Note inventory and allocation
    │   ├── enums/
    │   │   ├── ATMState.java             # Session phases
    │   │   ├── Denomination.java         # HUNDRED, FIFTY, TWENTY, TEN
    │   │   └── TransactionType.java      # WITHDRAWAL, DEPOSIT, BALANCE_INQUIRY
    │   ├── exceptions/
    │   │   └── ATMException.java         # Session, balance and cash errors
    │   ├── handlers/
    │   │   ├── CashHandler.java          # dispense()
    │   │   └── DenominationHandler.java  # Allocate one note value and pass on the rest
    │   ├── models/
    │   │   ├── Account.java              # Balance and account operations
    │   │   ├── Card.java                 # Card credentials and account reference
    │   │   └── Transaction.java          # id, type, amount, accountNumber
    │   ├── states/
    │   │   ├── ATMStateHandler.java      # Contract for session actions
    │   │   ├── AuthenticatedState.java   # Allow balance, deposit and withdrawal
    │   │   ├── CardInsertedState.java    # Verify the PIN before account access
    │   │   └── IdleState.java            # Wait for card insertion
    │   └── ATMDemo.java                  # Run the course scenarios
    └── test/java/com/systemdesign/lld/atm/
        └── AtmTest.java                  # Cash allocation and competing debits
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `core` | [ATM.java](./src/main/java/com/systemdesign/lld/atm/core/ATM.java) · [BankService.java](./src/main/java/com/systemdesign/lld/atm/core/BankService.java) · [CashDispenser.java](./src/main/java/com/systemdesign/lld/atm/core/CashDispenser.java) |
| `enums` | [ATMState.java](./src/main/java/com/systemdesign/lld/atm/enums/ATMState.java) · [Denomination.java](./src/main/java/com/systemdesign/lld/atm/enums/Denomination.java) · [TransactionType.java](./src/main/java/com/systemdesign/lld/atm/enums/TransactionType.java) |
| `exceptions` | [ATMException.java](./src/main/java/com/systemdesign/lld/atm/exceptions/ATMException.java) |
| `handlers` | [CashHandler.java](./src/main/java/com/systemdesign/lld/atm/handlers/CashHandler.java) · [DenominationHandler.java](./src/main/java/com/systemdesign/lld/atm/handlers/DenominationHandler.java) |
| `models` | [Account.java](./src/main/java/com/systemdesign/lld/atm/models/Account.java) · [Card.java](./src/main/java/com/systemdesign/lld/atm/models/Card.java) · [Transaction.java](./src/main/java/com/systemdesign/lld/atm/models/Transaction.java) |
| `states` | [ATMStateHandler.java](./src/main/java/com/systemdesign/lld/atm/states/ATMStateHandler.java) · [AuthenticatedState.java](./src/main/java/com/systemdesign/lld/atm/states/AuthenticatedState.java) · [CardInsertedState.java](./src/main/java/com/systemdesign/lld/atm/states/CardInsertedState.java) · [IdleState.java](./src/main/java/com/systemdesign/lld/atm/states/IdleState.java) |
| Main | [ATMDemo.java](./src/main/java/com/systemdesign/lld/atm/ATMDemo.java) |
| Local test | [AtmTest.java](./src/test/java/com/systemdesign/lld/atm/AtmTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-atm#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-atm#5-run-and-test)

From this folder, run the local check for **cash allocation and competing debits** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.atm.AtmTest
java -cp "$classes" com.systemdesign.lld.atm.ATMDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Cash allocation and competing debits

========== SCENARIO 1: Withdrawal ==========
Card CARD001 inserted successfully
Authentication successful for card CARD001
Balance: $5000.0
Dispensing $170: {HUNDRED=1, FIFTY=1, TWENTY=1}
Balance after withdrawal: $4830.0
Card ejected successfully

========== SCENARIO 2: Deposit ==========
Card CARD002 inserted successfully
Authentication successful for card CARD002
Balance: $1000.0
Deposited $500.0 successfully
Balance after deposit: $1500.0
Card ejected successfully

========== SCENARIO 3: Error Cases ==========
Card CARD001 inserted successfully
Authentication successful for card CARD001
Error: Insufficient funds. Account balance: $4830.0, requested: $100000.0
Card ejected successfully

========== Transaction History (ACC001) ==========
TXN1 | BALANCE_INQUIRY | $0.0
TXN2 | WITHDRAWAL | $170.0
TXN3 | BALANCE_INQUIRY | $0.0

ATM total cash remaining: $2930
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-atm#6-concurrency-and-thread-safety)

Account debits and note allocation protect different resources. Two withdrawals must never spend the same balance or the same banknotes. A failed dispense also needs a consistent account outcome.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
public synchronized void debit(double amount) {
    if (amount > balance) {
        throw new ATMException(
            "Insufficient funds. Account balance: $" + balance + ", requested: $" + amount
        );
    }
    balance -= amount;
}
```

```java
public synchronized void withdraw(double amount) {
    stateHandlers.get(currentState).withdraw(this, amount);
}

public synchronized void ejectCard() {
    stateHandlers.get(currentState).ejectCard(this);
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-atm#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Cash and Check Deposits</summary>

```java
interface Deposit {

    double applyTo(Account account);
}

class CashDeposit implements Deposit {
    private final double amount;
    public CashDeposit(double amount) { this.amount = amount; }

    @Override
    public double applyTo(Account account) {
        account.credit(amount);
        return amount;
    }
}

class CheckDeposit implements Deposit {
    private final double amount;
    public CheckDeposit(double amount) { this.amount = amount; }

    @Override
    public double applyTo(Account account) {

        return 0;
    }
}
```

</details>

<details>
<summary>Fast-Cash Presets</summary>

```java
enum FastCash {
    FORTY(40), HUNDRED(100), TWO_HUNDRED(200);

    private final int amount;
    FastCash(int amount) { this.amount = amount; }
    public int getAmount() { return amount; }
}

public synchronized void fastWithdraw(FastCash preset) {
    withdraw(preset.getAmount());
}
```

</details>

<details>
<summary>Card Blocking After Failed PIN Attempts</summary>

```java
class BankService {
    private final Map<String, Integer> failedAttempts = new ConcurrentHashMap<>();
    private final Set<String> blockedCards = ConcurrentHashMap.newKeySet();
    private static final int MAX_ATTEMPTS = 3;

    public Account authenticate(String cardNumber, String pin) {
        if (blockedCards.contains(cardNumber)) {
            throw new ATMException("Card is blocked. Contact your bank.");
        }
        Card card = cards.get(cardNumber);
        if (card == null || !card.getPin().equals(pin)) {
            int attempts = failedAttempts.merge(cardNumber, 1, Integer::sum);
            if (attempts >= MAX_ATTEMPTS) {
                blockedCards.add(cardNumber);
            }
            throw new ATMException("Incorrect PIN");
        }
        failedAttempts.remove(cardNumber);
        return accounts.get(card.getAccountNumber());
    }
}
```

</details>
