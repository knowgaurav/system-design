# Design Movie Booking System

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Seat locks`, `Expiration`, `Payment Strategy`, `Group booking`

`MovieBookingService` locates shows. `BookingManager` coordinates payment and confirmation. `SeatLockManager` protects a seat for one customer at one show until confirmation, release or expiry.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-movie-booking-system#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  A group requests seats A1 through A4. Another customer holds A3. Reject the whole request or find a different adjacent block before taking payment.

**Trace the demo** · [MovieBookingDemo](./src/main/java/com/systemdesign/lld/moviebooking/MovieBookingDemo.java)

Alice locks A2 and B2 together and pays 100. Both seats become `BOOKED`. Bob’s attempt to reserve the same pair then fails.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why include the show in the lock key?** | The same physical seat can be booked independently for two screenings. Locking only its seat ID would block unrelated customers. |
| **What if payment succeeds after expiry?** | Revalidate ownership and expiry before confirming. If another customer owns the seats, preserve that booking and compensate the earlier charge. |
| **How do you stop an old timer from unlocking a new hold?** | Check that the expiring reservation still owns those seats before release. Confirmation and expiry must agree on a single winner. |
| **How do you promote a waitlisted group?** | Recheck current availability and adjacency when seats are released. Offer a complete block and hold it for the promoted customer before accepting payment. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class PaymentStatus {
        <<enumeration>>
        SUCCESS
        FAILURE
        PENDING
    }

    class SeatStatus {
        <<enumeration>>
        AVAILABLE
        BOOKED
        LOCKED
    }

    class SeatType {
        <<enumeration>>
        REGULAR
        PREMIUM
        RECLINER
    }

    class User {
        -String id
        -String name
        -String email
    }

    class City {
        -String id
        -String name
    }

    class Movie {
        -String id
        -String title
        -int durationInMinutes
    }

    class Seat {
        -String id
        -int row
        -int col
        -SeatType type
        -SeatStatus status
    }

    class Screen {
        -String id
        -List~Seat~ seats
        +addSeat(Seat seat) void
    }

    class Cinema {
        -String id
        -String name
        -City city
        -List~Screen~ screens
    }

    class Show {
        -String id
        -Movie movie
        -Screen screen
        -LocalDateTime startTime
        -Map~SeatType, Double~ seatPrices
        -PricingStrategy pricingStrategy
        -Object lock
        +getSeatPrices() Map~SeatType, Double~
        +getLock() Object
    }

    class Payment {
        -String id
        -double amount
        -PaymentStatus status
        -String transactionId
    }

    class Booking {
        -String id
        -User user
        -Show show
        -List~Seat~ seats
        -double totalAmount
        -Payment payment
        +Booking(User user, Show show, List~Seat~ seats, double totalAmount, Payment payment)
    }

    class PricingStrategy {
        <<interface>>
        +calculatePrice(List~Seat~ seats, Map~SeatType, Double~ seatPrices) double
    }

    class WeekdayPricingStrategy {
        +calculatePrice(List~Seat~ seats, Map~SeatType, Double~ seatPrices) double
    }

    class WeekendPricingStrategy {
        +calculatePrice(List~Seat~ seats, Map~SeatType, Double~ seatPrices) double
    }

    class PaymentStrategy {
        <<interface>>
        +pay(double amount) Payment
        +refund(Payment payment) void
    }

    class CreditCardPaymentStrategy {
        -String cardNumber
        -String cvv
        +pay(double amount) Payment
        +refund(Payment payment) void
    }

    class SeatLockManager {
        -Map lockedSeats
        -Map expiryTasks
        +lockSeats(Show show, List~Seat~ seats, String userId) boolean
        +confirmSeats(Show show, List~Seat~ seats, String userId) boolean
        +unlockSeats(Show show, List~Seat~ seats, String userId) void
        +shutdown() void
    }

    class BookingManager {
        -SeatLockManager seatLockManager
        +createBooking(User user, Show show, List~Seat~ seats, PaymentStrategy paymentStrategy) Optional~Booking~
    }

    class MovieBookingService {
        -MovieBookingService instance
        -Map~String, City~ cities
        -Map~String, Cinema~ cinemas
        -Map~String, Movie~ movies
        -Map~String, User~ users
        -Map~String, Show~ shows
        -Map~Screen, Cinema~ screenToCinema
        -SeatLockManager seatLockManager
        -BookingManager bookingManager
        +getInstance() MovieBookingService
        +bookTickets(String userId, String showId, List~Seat~ desiredSeats, PaymentStrategy paymentStrategy) Optional~Booking~
        +findShows(String movieTitle, String cityName) List~Show~
        +shutdown() void
    }

    PricingStrategy <|.. WeekdayPricingStrategy
    PricingStrategy <|.. WeekendPricingStrategy
    PaymentStrategy <|.. CreditCardPaymentStrategy
    CreditCardPaymentStrategy ..> Payment
    Seat --> SeatType
    Seat --> SeatStatus
    Screen *-- Seat
    Cinema *-- Screen
    Cinema --> City
    Show --> Movie
    Show --> Screen
    Show --> PricingStrategy
    Payment --> PaymentStatus
    Booking --> User
    Booking --> Show
    Booking o--> Seat
    Booking --> Payment
    BookingManager --> SeatLockManager
    BookingManager ..> PaymentStrategy
    BookingManager ..> Booking
    MovieBookingService *-- SeatLockManager
    MovieBookingService *-- BookingManager
    MovieBookingService o--> Show
    MovieBookingService o--> Cinema
    MovieBookingService o--> Movie
    MovieBookingService o--> User
    MovieBookingService o--> City
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Validate a group | $O(K)$ | $O(1)$ | K seat lookups in the show’s lock map. |
| Hold a group | $O(K)$ | $O(K)$ | Record ownership of K seats as one unit. |
| Find adjacent seats | $O(S)$ | $O(1)$ | Scan S seats in row order and reset at each aisle or row boundary. |

---

## Project Layout

```text
design-movie-booking-system/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/moviebooking/
    │   ├── enums/
    │   │   ├── PaymentStatus.java                  # SUCCESS, FAILURE, PENDING
    │   │   ├── SeatStatus.java                     # AVAILABLE, BOOKED, LOCKED
    │   │   └── SeatType.java                       # REGULAR, PREMIUM, RECLINER
    │   ├── models/
    │   │   ├── Booking.java                        # id, user, show, seats
    │   │   ├── Cinema.java                         # id, name, city, screens
    │   │   ├── City.java                           # id, name
    │   │   ├── Movie.java                          # id, title, durationInMinutes
    │   │   ├── Payment.java                        # id, amount, status, transactionId
    │   │   ├── Screen.java                         # addSeat()
    │   │   ├── Seat.java                           # id, row, col, type
    │   │   ├── Show.java                           # id, movie, screen, startTime
    │   │   └── User.java                           # id, name, email
    │   ├── strategies/
    │   │   ├── payment/
    │   │   │   ├── CreditCardPaymentStrategy.java  # PaymentStrategy · pay(), refund()
    │   │   │   └── PaymentStrategy.java            # pay(), refund()
    │   │   └── pricing/
    │   │       ├── PricingStrategy.java            # calculatePrice()
    │   │       ├── WeekdayPricingStrategy.java     # PricingStrategy · calculatePrice()
    │   │       └── WeekendPricingStrategy.java     # PricingStrategy · calculatePrice()
    │   ├── BookingManager.java                     # createBooking()
    │   ├── MovieBookingDemo.java                   # Run the course scenarios
    │   ├── MovieBookingService.java                # addCity(), addCinema()
    │   └── SeatLockManager.java                    # Temporary seat claims per show
    └── test/java/com/systemdesign/lld/moviebooking/
        └── ShowtimeTest.java                       # Seat category pricing
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `enums` | [PaymentStatus.java](./src/main/java/com/systemdesign/lld/moviebooking/enums/PaymentStatus.java) · [SeatStatus.java](./src/main/java/com/systemdesign/lld/moviebooking/enums/SeatStatus.java) · [SeatType.java](./src/main/java/com/systemdesign/lld/moviebooking/enums/SeatType.java) |
| `models` | [Booking.java](./src/main/java/com/systemdesign/lld/moviebooking/models/Booking.java) · [Cinema.java](./src/main/java/com/systemdesign/lld/moviebooking/models/Cinema.java) · [City.java](./src/main/java/com/systemdesign/lld/moviebooking/models/City.java) · [Movie.java](./src/main/java/com/systemdesign/lld/moviebooking/models/Movie.java) · [Payment.java](./src/main/java/com/systemdesign/lld/moviebooking/models/Payment.java) · [Screen.java](./src/main/java/com/systemdesign/lld/moviebooking/models/Screen.java) · [Seat.java](./src/main/java/com/systemdesign/lld/moviebooking/models/Seat.java) · [Show.java](./src/main/java/com/systemdesign/lld/moviebooking/models/Show.java) · [User.java](./src/main/java/com/systemdesign/lld/moviebooking/models/User.java) |
| `strategies/payment` | [CreditCardPaymentStrategy.java](./src/main/java/com/systemdesign/lld/moviebooking/strategies/payment/CreditCardPaymentStrategy.java) · [PaymentStrategy.java](./src/main/java/com/systemdesign/lld/moviebooking/strategies/payment/PaymentStrategy.java) |
| `strategies/pricing` | [PricingStrategy.java](./src/main/java/com/systemdesign/lld/moviebooking/strategies/pricing/PricingStrategy.java) · [WeekdayPricingStrategy.java](./src/main/java/com/systemdesign/lld/moviebooking/strategies/pricing/WeekdayPricingStrategy.java) · [WeekendPricingStrategy.java](./src/main/java/com/systemdesign/lld/moviebooking/strategies/pricing/WeekendPricingStrategy.java) |
| Main | [BookingManager.java](./src/main/java/com/systemdesign/lld/moviebooking/BookingManager.java) · [MovieBookingDemo.java](./src/main/java/com/systemdesign/lld/moviebooking/MovieBookingDemo.java) · [MovieBookingService.java](./src/main/java/com/systemdesign/lld/moviebooking/MovieBookingService.java) · [SeatLockManager.java](./src/main/java/com/systemdesign/lld/moviebooking/SeatLockManager.java) |
| Local test | [ShowtimeTest.java](./src/test/java/com/systemdesign/lld/moviebooking/ShowtimeTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-movie-booking-system#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-movie-booking-system#5-run-and-test)

From this folder, run the local check for **seat category pricing** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.moviebooking.ShowtimeTest
java -cp "$classes" com.systemdesign.lld.moviebooking.MovieBookingDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Seat category pricing

--- Alice's Booking Flow ---
Available seats for 'Avengers: Endgame' at 2026-12-28T18:04:44.583131: [A1, B1, A2, B2, A3, B3, A4, B4, A5, B5, A6, B6, A7, B7, A8, B8, A9, B9, A10, B10]
Alice selects seats: [A2, B2]
Locked seats: [A2, B2] for user d8d8fac8-b605-45ba-b73b-2fc21c12a3ea
Processing credit card payment of $100.00

--- Booking Successful! ---
Booking ID: d470b346-a4de-4dff-8e6f-30b997575794
User: Alice
Movie: Avengers: Endgame
Seats: [A2, B2]
Total Amount: $100.0
Payment Status: SUCCESS

Seat status after Alice's booking:
Seat A2 status: BOOKED
Seat B2 status: BOOKED

--- Bob tries to book the same seats ---
Seat A2 is not available.
Could not lock the selected seats. They may already be taken.
Bob's booking was correctly rejected: those seats are already taken.
Shutting down SeatLockManager scheduler.
MovieTicketBookingSystem has been shut down.
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-movie-booking-system#6-concurrency-and-thread-safety)

The lock belongs to the show. Verify every requested seat before claiming the group. A lock for the same physical seat at another show is independent.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
public boolean lockSeats(Show show, List<Seat> seats, String userId) {
    synchronized (show.getLock()) {
        for (Seat seat : seats) {
            if (seat.getStatus() != SeatStatus.AVAILABLE) {
                System.out.println("Seat " + seat.getId() + " is not available.");
                return false;
            }
        }
        for (Seat seat : seats) {
            seat.setStatus(SeatStatus.LOCKED);
        }

        return true;
    }
}
```

```java
public void unlockSeats(Show show, List<Seat> seats, String userId) {
    synchronized (show.getLock()) {
        Map<Seat, String> showLocks = lockedSeats.get(show);
        if (showLocks == null) return;
        for (Seat seat : seats) {
            if (showLocks.containsKey(seat) && showLocks.get(seat).equals(userId)) {
                showLocks.remove(seat);

                if (seat.getStatus() == SeatStatus.LOCKED) {
                    seat.setStatus(SeatStatus.AVAILABLE);
                }
            }
        }
    }
}
```

```java
if (payment.getStatus() == PaymentStatus.SUCCESS) {

    if (!seatLockManager.confirmSeats(show, seats, user.getId())) {
        paymentStrategy.refund(payment);
        return Optional.empty();
    }
    return Optional.of(new Booking(user, show, seats, totalAmount, payment));
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-movie-booking-system#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Dynamic Demand-Based Pricing</summary>

```java
class DemandPricingStrategy implements PricingStrategy {
    private final PricingStrategy base;
    private final Supplier<Double> occupancyRatio;

    public DemandPricingStrategy(PricingStrategy base, Supplier<Double> occupancyRatio) {
        this.base = base;
        this.occupancyRatio = occupancyRatio;
    }

    @Override
    public double calculatePrice(List<Seat> seats, Map<SeatType, Double> seatPrices) {
        double multiplier = occupancyRatio.get() > 0.7 ? 1.3 : 1.0;
        return base.calculatePrice(seats, seatPrices) * multiplier;
    }
}
```

</details>

<details>
<summary>Waitlist When a Show Sells Out</summary>

```java
class WaitlistManager {
    private final Map<Show, Queue<User>> waitlists = new ConcurrentHashMap<>();

    public void join(Show show, User user) {
        waitlists.computeIfAbsent(show, k -> new ConcurrentLinkedQueue<>()).add(user);
    }

    public void onSeatsFreed(Show show, int count) {
        Queue<User> queue = waitlists.get(show);
        if (queue == null) return;
        for (int i = 0; i < count; i++) {
            User next = queue.poll();
            if (next == null) break;
            next.notify("A seat opened up for show " + show.getId());
        }
    }
}
```

</details>

<details>
<summary>Group Booking With Adjacent Seats</summary>

```java
class AdjacentSeatStrategy {

    public List<Seat> findSeats(Map<Integer, List<Seat>> seatsByRow, int count) {
        for (List<Seat> row : seatsByRow.values()) {
            int run = 0;
            for (int i = 0; i < row.size(); i++) {
                run = (row.get(i).getStatus() == SeatStatus.AVAILABLE) ? run + 1 : 0;
                if (run == count) {
                    return new ArrayList<>(row.subList(i - count + 1, i + 1));
                }
            }
        }
        return Collections.emptyList();
    }
}
```

</details>

<details>
<summary>Cancellation and Refund Window</summary>

```java
public double cancelBooking(Booking booking) {
    Show show = booking.getShow();
    synchronized (show.getLock()) {
        long hoursToShow = Duration.between(
                LocalDateTime.now(), show.getStartTime()).toHours();
        double refundRate = hoursToShow >= 24 ? 1.0 : hoursToShow >= 4 ? 0.5 : 0.0;
        double refund = booking.getTotalAmount() * refundRate;

        for (Seat seat : booking.getSeats()) {
            seat.setStatus(SeatStatus.AVAILABLE);
        }

        return refund;
    }
}
```

</details>
