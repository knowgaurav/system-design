# Design ATM

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Session state, bank adapter

Insert a card, authenticate and perform deposits or withdrawals with a bank adapter and a configurable cash dispenser.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class ATMDemo {
        +main()
    }
    class ATM {
        +policy()
        +insert()
        +verify()
        +balance()
    }
    class BankService {
        +open()
        +blocked()
        +authenticate()
    }
    class DenominationHandler {
        +load()
        +withdraw()
    }
    class CashDispenser {
        +refill()
        +dispense()
    }
    class Card
    class AccountProvider
    class Account
    ATMDemo ..> ATM
    ATMDemo ..> BankService
    ATMDemo ..> DenominationHandler
    ATMDemo ..> CashDispenser
    ATMDemo ..> Card
    ATM ..> BankService
    ATM ..> CashDispenser
    ATM ..> Card
    ATM ..> AccountProvider
    ATM ..> Account
    BankService ..|> AccountProvider
    BankService ..> Account
    DenominationHandler ..> CashDispenser
    AccountProvider ..> Account
    Account --|> AccountProvider
```

### Rules and scope

Three failed attempts eject the card. Withdrawals return a note count. The adapter owns authentication and the atomic balance check. The test uses a simulated bank.

## Complexity and Trade-offs

Local operations are O(1) plus the bank call. Serializing one session keeps note counts consistent. A physical dispenser would need recovery for a debit followed by a hardware failure.

## Extensions

Bank-wide card blocking, fast cash, cash deposits and deferred check clearing.

Pending checks do not affect spendable funds until cleared. Keeping processed identifiers prevents duplicate credits but grows the ledger. Credentials here are simulated by an injected verifier.

## Concurrency and Thread Safety

The ATM monitor protects session changes. Every terminal shares the same bank ledger, where debit and check clearing each hold the account lock.

## Test Coverage

- **Behavior**  [`cashAndBalance`](./src/test/java/com/systemdesign/lld/atm/AtmTest.java), [`ejectAfterFailures`](./src/test/java/com/systemdesign/lld/atm/AtmTest.java), [`declinedWithdrawal`](./src/test/java/com/systemdesign/lld/atm/AtmTest.java), [`pendingCheck`](./src/test/java/com/systemdesign/lld/atm/AtmTest.java), [`persistentBlock`](./src/test/java/com/systemdesign/lld/atm/AtmTest.java)
- **Concurrency**  [`sharedFunds`](./src/main/java/com/systemdesign/lld/atm/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`ATMDemo.java`](./src/main/java/com/systemdesign/lld/atm/ATMDemo.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/atm/concurrency/ConcurrencyDemo.java)

**core**

- [`ATM.java`](./src/main/java/com/systemdesign/lld/atm/core/ATM.java)
- [`BankService.java`](./src/main/java/com/systemdesign/lld/atm/core/BankService.java)
- [`CashDispenser.java`](./src/main/java/com/systemdesign/lld/atm/core/CashDispenser.java)

**enums**

- [`ATMState.java`](./src/main/java/com/systemdesign/lld/atm/enums/ATMState.java)
- [`Denomination.java`](./src/main/java/com/systemdesign/lld/atm/enums/Denomination.java)
- [`TransactionType.java`](./src/main/java/com/systemdesign/lld/atm/enums/TransactionType.java)

**exceptions**

- [`ATMException.java`](./src/main/java/com/systemdesign/lld/atm/exceptions/ATMException.java)

**extensions**

- [`AccountProvider.java`](./src/main/java/com/systemdesign/lld/atm/extensions/AccountProvider.java)
- [`WithdrawalPolicy.java`](./src/main/java/com/systemdesign/lld/atm/extensions/WithdrawalPolicy.java)

**handlers**

- [`CashHandler.java`](./src/main/java/com/systemdesign/lld/atm/handlers/CashHandler.java)
- [`DenominationHandler.java`](./src/main/java/com/systemdesign/lld/atm/handlers/DenominationHandler.java)

**models**

- [`Account.java`](./src/main/java/com/systemdesign/lld/atm/models/Account.java)
- [`Card.java`](./src/main/java/com/systemdesign/lld/atm/models/Card.java)
- [`Transaction.java`](./src/main/java/com/systemdesign/lld/atm/models/Transaction.java)

**states**

- [`ATMStateHandler.java`](./src/main/java/com/systemdesign/lld/atm/states/ATMStateHandler.java)
- [`AuthenticatedState.java`](./src/main/java/com/systemdesign/lld/atm/states/AuthenticatedState.java)
- [`CardInsertedState.java`](./src/main/java/com/systemdesign/lld/atm/states/CardInsertedState.java)
- [`IdleState.java`](./src/main/java/com/systemdesign/lld/atm/states/IdleState.java)

**tests**

- [`AtmTest.java`](./src/test/java/com/systemdesign/lld/atm/AtmTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.atm.AtmTest
java -cp out com.systemdesign.lld.atm.ATMDemo
java -cp out com.systemdesign.lld.atm.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] cashAndBalance
  [PASS] ejectAfterFailures
  [PASS] declinedWithdrawal
  [PASS] pendingCheck
  [PASS] persistentBlock
  [PASS] sharedFunds
Results: 6 passed, 0 failed
Available before clearing = 100
After clearing = 150
Transaction[type=WITHDRAW, amount=50, balance=100]
Verified sharedFunds
```
