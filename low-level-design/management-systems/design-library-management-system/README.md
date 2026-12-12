# Design Library Management System

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Copy catalog, loan policy

Find available copies by title or author, issue loans and calculate overdue days on return.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class LibraryManagementDemo {
        +main()
    }
    class LibraryManagementSystem {
        +add()
        +hold()
        +borrow()
        +checkIn()
    }
    class ItemFactory {
        +magazine()
        +book()
        +copy()
    }
    class Book {
        +type()
    }
    class BookCopy
    class TransactionService {
        +add()
        +available()
        +borrow()
        +checkIn()
    }
    class CheckedOutState {
        +name()
        +allows()
    }
    class FinePolicy
    LibraryManagementDemo ..> LibraryManagementSystem
    LibraryManagementDemo ..> ItemFactory
    LibraryManagementDemo ..> Book
    LibraryManagementDemo ..> BookCopy
    LibraryManagementDemo ..> FinePolicy
    LibraryManagementSystem ..> BookCopy
    LibraryManagementSystem ..> TransactionService
    LibraryManagementSystem ..> CheckedOutState
    LibraryManagementSystem ..> FinePolicy
    ItemFactory ..> BookCopy
    TransactionService ..> BookCopy
```

### Rules and scope

Each physical copy has a unique barcode. A member may borrow up to the configured limit. The due date itself incurs no overdue days.

## Complexity and Trade-offs

Availability scans all copies in barcode order. The member limit takes O(L) for L open loans. A per-member counter would make issuance faster but must stay in sync on returns.

## Extensions

FIFO holds, overdue charges, digital licenses and recommendations.

Recommendations scan available books for previously borrowed authors. E-book capacity counts concurrent licenses per title. Fine policies consume overdue days.

## Concurrency and Thread Safety

Returning a copy and checking the reservation queue are serialized at the lending desk. An expired digital loan releases its license inside the next checkout.

## Test Coverage

- **Behavior**  [`copyAvailability`](./src/test/java/com/systemdesign/lld/library/LibraryTest.java), [`lateReturn`](./src/test/java/com/systemdesign/lld/library/LibraryTest.java), [`dueDate`](./src/test/java/com/systemdesign/lld/library/LibraryTest.java), [`holdsAndFines`](./src/test/java/com/systemdesign/lld/library/LibraryTest.java), [`licenseExpiry`](./src/test/java/com/systemdesign/lld/library/LibraryTest.java), [`titleSearchAndCheckout`](./src/test/java/com/systemdesign/lld/library/LibraryTest.java)
- **Concurrency**  [`limitedDownloads`](./src/main/java/com/systemdesign/lld/library/concurrency/ConcurrencyDemo.java)

The course tree labels one directory `enum`. Its Java package is `enums` because `enum` is a keyword. IDEs that infer package names from directories may flag the mismatch. The commands below compile the files explicitly.

## Project Layout

**Entry points**

- [`LibraryManagementDemo.java`](./src/main/java/com/systemdesign/lld/library/LibraryManagementDemo.java)
- [`LibraryManagementSystem.java`](./src/main/java/com/systemdesign/lld/library/LibraryManagementSystem.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/library/concurrency/ConcurrencyDemo.java)

**entities**

- [`Book.java`](./src/main/java/com/systemdesign/lld/library/entities/Book.java)
- [`BookCopy.java`](./src/main/java/com/systemdesign/lld/library/entities/BookCopy.java)
- [`LibraryItem.java`](./src/main/java/com/systemdesign/lld/library/entities/LibraryItem.java)
- [`Loan.java`](./src/main/java/com/systemdesign/lld/library/entities/Loan.java)
- [`Magazine.java`](./src/main/java/com/systemdesign/lld/library/entities/Magazine.java)
- [`Member.java`](./src/main/java/com/systemdesign/lld/library/entities/Member.java)

**enum**

- [`ItemType.java`](./src/main/java/com/systemdesign/lld/library/enum/ItemType.java)

**extensions**

- [`FinePolicy.java`](./src/main/java/com/systemdesign/lld/library/extensions/FinePolicy.java)

**factory**

- [`ItemFactory.java`](./src/main/java/com/systemdesign/lld/library/factory/ItemFactory.java)

**services**

- [`TransactionService.java`](./src/main/java/com/systemdesign/lld/library/services/TransactionService.java)

**states**

- [`AvailableState.java`](./src/main/java/com/systemdesign/lld/library/states/AvailableState.java)
- [`CheckedOutState.java`](./src/main/java/com/systemdesign/lld/library/states/CheckedOutState.java)
- [`ItemState.java`](./src/main/java/com/systemdesign/lld/library/states/ItemState.java)
- [`OnHoldState.java`](./src/main/java/com/systemdesign/lld/library/states/OnHoldState.java)

**strategy**

- [`SearchByAuthorStrategy.java`](./src/main/java/com/systemdesign/lld/library/strategy/SearchByAuthorStrategy.java)
- [`SearchByTitleStrategy.java`](./src/main/java/com/systemdesign/lld/library/strategy/SearchByTitleStrategy.java)
- [`SearchStrategy.java`](./src/main/java/com/systemdesign/lld/library/strategy/SearchStrategy.java)

**tests**

- [`LibraryTest.java`](./src/test/java/com/systemdesign/lld/library/LibraryTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.library.LibraryTest
java -cp out com.systemdesign.lld.library.LibraryManagementDemo
java -cp out com.systemdesign.lld.library.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] copyAvailability
  [PASS] lateReturn
  [PASS] dueDate
  [PASS] holdsAndFines
  [PASS] licenseExpiry
  [PASS] limitedDownloads
  [PASS] titleSearchAndCheckout
Results: 7 passed, 0 failed
Late fee = 75
Loan[copy=BookCopy[barcode=1, title=Rivers, author=Lee], member=B, borrowed=1970-01-11, due=1970-01-18]
[BookCopy[barcode=02, title=Fields, author=Lee]]
Verified limitedDownloads
```
