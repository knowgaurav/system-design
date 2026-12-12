# Design Library Management System

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Copy identity`, `State`, `Holds`, `Search Strategy`

`LibraryItem` describes a catalog entry. `BookCopy` gives a particular copy its own identity and `ItemState`. `TransactionService` records who borrowed it and when it is due.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-library-management-system#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  A library has two copies of one title. Returning copy A can satisfy a waiting member while copy B remains checked out. A title alone cannot identify the loan.

**Trace the demo** · [LibraryManagementDemo](./src/main/java/com/systemdesign/lld/library/LibraryManagementDemo.java)

Checking out one copy of *The Hobbit* drops availability from two to one. Returning `B001-c1` restores that copy. The title remains in the catalog throughout.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why attach state to the copy?** | Two copies of one book may be available and checked out at the same time. Their bibliographic details can still be shared. |
| **Who gets a returned copy?** | If a hold queue exists, give its first eligible member priority. The state change and queue update must complete before another borrower sees availability. |
| **How would you add a different search criterion?** | Implement `SearchStrategy` alongside title and author matching. Borrowing rules still operate on the selected copy. |
| **How does digital lending differ?** | A title may have a finite number of concurrent licenses. Claim a license when lending and release it at expiry, even without a physical return. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class ItemType {
        <<enumeration>>
        BOOK
        MAGAZINE
    }

    class Member {
        -String id
        -String name
        -List~Loan~ loans
        +update(LibraryItem item) void
        +addLoan(Loan loan) void
        +removeLoan(Loan loan) void
    }

    class LibraryItem {
        <<abstract>>
        -String id
        -String title
        #List~BookCopy~ copies
        -List~Member~ observers
        +addCopy(BookCopy copy) void
        +addObserver(Member member) void
        +removeObserver(Member member) void
        +notifyObservers() void
        +getAuthorOrPublisher() String
        +getAvailableCopyCount() long
        +hasObservers() boolean
        +isObserver(Member member) boolean
    }

    class Book {
        -String author
        +getAuthorOrPublisher() String
    }

    class Magazine {
        -String publisher
        +getAuthorOrPublisher() String
    }

    class BookCopy {
        -String id
        -LibraryItem item
        -ItemState currentState
        +checkout(Member member) void
        +returnItem() void
        +placeHold(Member member) void
        +setState(ItemState state) void
        +isAvailable() boolean
    }

    class ItemFactory {
        +createItem(ItemType type, String id, String title, String authorOrPublisher) LibraryItem
    }

    class Loan {
        -BookCopy copy
        -Member member
        -LocalDate checkoutDate
    }

    class SearchStrategy {
        <<interface>>
        +search(String query, List~LibraryItem~ items) List~LibraryItem~
    }

    class SearchByTitleStrategy {
        +search(String query, List~LibraryItem~ items) List~LibraryItem~
    }

    class SearchByAuthorStrategy {
        +search(String query, List~LibraryItem~ items) List~LibraryItem~
    }

    class ItemState {
        <<interface>>
        +checkout(BookCopy copy, Member member) void
        +returnItem(BookCopy copy) void
        +placeHold(BookCopy copy, Member member) void
    }

    class AvailableState {
        +checkout(BookCopy copy, Member member) void
        +returnItem(BookCopy copy) void
        +placeHold(BookCopy copy, Member member) void
    }

    class CheckedOutState {
        +checkout(BookCopy copy, Member member) void
        +returnItem(BookCopy copy) void
        +placeHold(BookCopy copy, Member member) void
    }

    class OnHoldState {
        +checkout(BookCopy copy, Member member) void
        +returnItem(BookCopy copy) void
        +placeHold(BookCopy copy, Member member) void
    }

    class TransactionService {
        -TransactionService INSTANCE
        -Map~String, Loan~ activeLoans
        +getInstance() TransactionService
        +createLoan(BookCopy copy, Member member) void
        +endLoan(BookCopy copy) void
    }

    class LibraryManagementSystem {
        -LibraryManagementSystem INSTANCE
        -Map~String, LibraryItem~ catalog
        -Map~String, Member~ members
        -Map~String, BookCopy~ copies
        +getInstance() LibraryManagementSystem
        +addItem(ItemType type, String id, String title, String author, int numCopies) List~BookCopy~
        +addMember(String id, String name) Member
        +checkout(String memberId, String copyId) void
        +returnItem(String copyId) void
        +placeHold(String memberId, String itemId) void
        +search(String query, SearchStrategy strategy) List~LibraryItem~
        +printCatalog() void
    }

    LibraryItem <|-- Book
    LibraryItem <|-- Magazine
    SearchStrategy <|.. SearchByTitleStrategy
    SearchStrategy <|.. SearchByAuthorStrategy
    ItemState <|.. AvailableState
    ItemState <|.. CheckedOutState
    ItemState <|.. OnHoldState
    LibraryItem o--> BookCopy : manages copies
    LibraryItem o--> Member : observers
    BookCopy --> LibraryItem : belongs to
    BookCopy o--> ItemState : currentState
    Loan --> BookCopy
    Loan --> Member
    Member o--> Loan : loans
    TransactionService o--> Loan : activeLoans
    TransactionService ..> Loan : creates
    AvailableState ..> TransactionService
    OnHoldState ..> TransactionService
    LibraryManagementSystem o--> LibraryItem : catalog
    LibraryManagementSystem o--> Member : members
    LibraryManagementSystem o--> BookCopy : copies
    LibraryManagementSystem ..> ItemFactory : uses
    LibraryManagementSystem ..> SearchStrategy : uses
    LibraryManagementSystem ..> TransactionService
    ItemFactory ..> Book : creates
    ItemFactory ..> Magazine : creates
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Check a known copy | $O(1)$ | $O(1)$ | Inspect its current state. |
| Search the catalog | $O(N)$ | $O(K)$ | Scan N entries and collect K matches, assuming fixed-size metadata. |

---

## Project Layout

```text
design-library-management-system/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/library/
    │   ├── entities/
    │   │   ├── Book.java                    # author
    │   │   ├── BookCopy.java                # checkout(), returnItem()
    │   │   ├── LibraryItem.java             # addCopy(), addObserver()
    │   │   ├── Loan.java                    # copy, member, checkoutDate
    │   │   ├── Magazine.java                # publisher
    │   │   └── Member.java                  # update(), addLoan()
    │   ├── enum/
    │   │   └── ItemType.java                # BOOK, MAGAZINE
    │   ├── factory/
    │   │   └── ItemFactory.java             # createItem()
    │   ├── services/
    │   │   └── TransactionService.java      # createLoan(), endLoan()
    │   ├── states/
    │   │   ├── AvailableState.java          # checkout(), returnItem()
    │   │   ├── CheckedOutState.java         # checkout(), returnItem()
    │   │   ├── ItemState.java               # checkout(), returnItem()
    │   │   └── OnHoldState.java             # checkout(), returnItem()
    │   ├── strategy/
    │   │   ├── SearchByAuthorStrategy.java  # SearchStrategy · search()
    │   │   ├── SearchByTitleStrategy.java   # SearchStrategy · search()
    │   │   └── SearchStrategy.java          # search()
    │   ├── LibraryManagementDemo.java       # Run the course scenarios
    │   └── LibraryManagementSystem.java     # addItem(), addMember()
    └── test/java/com/systemdesign/lld/library/
        └── LibraryTest.java                 # Copy availability during a loan
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `entities` | [Book.java](./src/main/java/com/systemdesign/lld/library/entities/Book.java) · [BookCopy.java](./src/main/java/com/systemdesign/lld/library/entities/BookCopy.java) · [LibraryItem.java](./src/main/java/com/systemdesign/lld/library/entities/LibraryItem.java) · [Loan.java](./src/main/java/com/systemdesign/lld/library/entities/Loan.java) · [Magazine.java](./src/main/java/com/systemdesign/lld/library/entities/Magazine.java) · [Member.java](./src/main/java/com/systemdesign/lld/library/entities/Member.java) |
| `enum` | [ItemType.java](./src/main/java/com/systemdesign/lld/library/enum/ItemType.java) |
| `factory` | [ItemFactory.java](./src/main/java/com/systemdesign/lld/library/factory/ItemFactory.java) |
| `services` | [TransactionService.java](./src/main/java/com/systemdesign/lld/library/services/TransactionService.java) |
| `states` | [AvailableState.java](./src/main/java/com/systemdesign/lld/library/states/AvailableState.java) · [CheckedOutState.java](./src/main/java/com/systemdesign/lld/library/states/CheckedOutState.java) · [ItemState.java](./src/main/java/com/systemdesign/lld/library/states/ItemState.java) · [OnHoldState.java](./src/main/java/com/systemdesign/lld/library/states/OnHoldState.java) |
| `strategy` | [SearchByAuthorStrategy.java](./src/main/java/com/systemdesign/lld/library/strategy/SearchByAuthorStrategy.java) · [SearchByTitleStrategy.java](./src/main/java/com/systemdesign/lld/library/strategy/SearchByTitleStrategy.java) · [SearchStrategy.java](./src/main/java/com/systemdesign/lld/library/strategy/SearchStrategy.java) |
| Main | [LibraryManagementDemo.java](./src/main/java/com/systemdesign/lld/library/LibraryManagementDemo.java) · [LibraryManagementSystem.java](./src/main/java/com/systemdesign/lld/library/LibraryManagementSystem.java) |
| Local test | [LibraryTest.java](./src/test/java/com/systemdesign/lld/library/LibraryTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-library-management-system#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-library-management-system#5-run-and-test)

From this folder, run the local check for **copy availability during a loan** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.library.LibraryTest
java -cp "$classes" com.systemdesign.lld.library.LibraryManagementDemo
```

<details>
<summary>Sample output from one run</summary>

```text
C checked out by Ari
C returned.
Passed — Copy availability during a loan

=== Setting up the Library ===
Added 2 copies of 'The Hobbit'
Added 1 copies of 'Dune'
Added 3 copies of 'National Geographic'

--- Library Catalog ---
ID: B001, Title: The Hobbit, Author/Publisher: J.R.R. Tolkien, Available: 2
ID: M001, Title: National Geographic, Author/Publisher: NatGeo Society, Available: 3
ID: B002, Title: Dune, Author/Publisher: Frank Herbert, Available: 1
-----------------------


=== Scenario 1: Searching for Items ===
Searching for title 'Dune':
Found: Dune

Searching for author 'Tolkien':
Found: The Hobbit


=== Scenario 2: Checkout and Return ===
B001-c1 checked out by Alice
B002-c1 checked out by Bob

--- Library Catalog ---
ID: B001, Title: The Hobbit, Author/Publisher: J.R.R. Tolkien, Available: 1
ID: M001, Title: National Geographic, Author/Publisher: NatGeo Society, Available: 3
ID: B002, Title: Dune, Author/Publisher: Frank Herbert, Available: 0
-----------------------

Attempting to checkout an already checked-out book:
B001-c1 is already checked out.

Alice returns The Hobbit:
B001-c1 returned.

--- Library Catalog ---
ID: B001, Title: The Hobbit, Author/Publisher: J.R.R. Tolkien, Available: 2
ID: M001, Title: National Geographic, Author/Publisher: NatGeo Society, Available: 3
ID: B002, Title: Dune, Author/Publisher: Frank Herbert, Available: 0
-----------------------



=== Scenario 3: Placing a Hold ===
Dune is checked out by Bob. Charlie places a hold.
Charlie placed a hold on 'Dune'

Bob returns Dune. Charlie should be notified.
B002-c1 returned.
Notifying 1 observers for 'Dune'...
NOTIFICATION for Charlie: The book 'Dune' you placed a hold on is now available!

Charlie checks out the book that was on hold for him.
Hold fulfilled. B002-c1 checked out by Charlie

Trying to check out the same on-hold item by another member (Alice):
B002-c1 is already checked out.

--- Library Catalog ---
ID: B001, Title: The Hobbit, Author/Publisher: J.R.R. Tolkien, Available: 2
ID: M001, Title: National Geographic, Author/Publisher: NatGeo Society, Available: 3
ID: B002, Title: Dune, Author/Publisher: Frank Herbert, Available: 0
-----------------------
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-library-management-system#6-concurrency-and-thread-safety)

Two members can request the same copy. Recheck its state before committing a loan. A return and a queued hold must agree about who has the next claim.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
public synchronized void createLoan(BookCopy copy, Member member) {

    if (activeLoans.containsKey(copy.getId())) {
        throw new IllegalStateException("This copy is already on loan.");
    }
    Loan loan = new Loan(copy, member);
    activeLoans.put(copy.getId(), loan);
    member.addLoan(loan);
}
```

```java
public void checkout(Member member) {

    synchronized (this) {
        currentState.checkout(this, member);
    }
}
```

```java
class BookCopy {

    private volatile ItemState currentState;

    public boolean isAvailable() {
        return currentState instanceof AvailableState;
    }

}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-library-management-system#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Overdue Fines</summary>

```java
interface FineStrategy {
    double calculateFine(Loan loan, LocalDate returnDate);
}

class PerDayFineStrategy implements FineStrategy {
    private static final double RATE_PER_DAY = 1.0;
    private static final int LOAN_PERIOD_DAYS = 14;

    @Override
    public double calculateFine(Loan loan, LocalDate returnDate) {
        LocalDate dueDate = loan.getCheckoutDate().plusDays(LOAN_PERIOD_DAYS);
        long overdue = ChronoUnit.DAYS.between(dueDate, returnDate);
        return overdue > 0 ? overdue * RATE_PER_DAY : 0.0;
    }
}
```

</details>

<details>
<summary>Reservation and Hold Queue Ordering</summary>

```java
class HoldQueue {
    private final Queue<Member> waiting = new LinkedList<>();

    public void addHold(Member member) {
        if (!waiting.contains(member)) waiting.offer(member);
    }

    public Member nextInLine() {
        return waiting.peek();
    }

    public void fulfillFront() {
        waiting.poll();
    }

    public boolean isEmpty() {
        return waiting.isEmpty();
    }
}
```

</details>

<details>
<summary>E-Book Lending Limits</summary>

```java
class EBook extends LibraryItem {
    private final int totalLicenses;
    private int activeLoans = 0;

    public EBook(String id, String title, String author, int totalLicenses) {
        super(id, title, author);
        this.totalLicenses = totalLicenses;
    }

    public synchronized boolean lend() {
        if (activeLoans >= totalLicenses) return false;
        activeLoans++;
        return true;
    }

    public synchronized void returnLicense() {
        if (activeLoans > 0) activeLoans--;
    }
}
```

</details>

<details>
<summary>Recommendations</summary>

```java
interface RecommendationStrategy {
    List<LibraryItem> recommend(Member member, List<LibraryItem> catalog);
}

class SameAuthorStrategy implements RecommendationStrategy {
    @Override
    public List<LibraryItem> recommend(Member member, List<LibraryItem> catalog) {
        Set<String> authors = member.getLoans().stream()
                .map(loan -> loan.getCopy().getItem().getAuthorOrPublisher())
                .collect(Collectors.toSet());
        return catalog.stream()
                .filter(item -> authors.contains(item.getAuthorOrPublisher()))
                .collect(Collectors.toList());
    }
}
```

</details>
