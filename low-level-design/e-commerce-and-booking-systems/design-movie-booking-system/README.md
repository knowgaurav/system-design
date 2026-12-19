# Design Movie Booking System

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Seat holds, expiration

Reserve several seats for one screening and confirm or cancel them using a hold token.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class MovieBookingDemo {
        +main()
    }
    class BookingManager {
        +reserve()
        +promote()
        +pay()
        +cancel()
    }
    class Screen {
        +codes()
    }
    class SeatLockManager {
        +available()
        +reserve()
        +confirm()
        +cancel()
    }
    class Show
    class WeekendPricingStrategy {
        +unit()
    }
    class MovieBookingService {
        +add()
        +upcoming()
    }
    class WeekdayPricingStrategy {
        +unit()
    }
    MovieBookingDemo ..> BookingManager
    MovieBookingDemo ..> Screen
    MovieBookingDemo ..> Show
    MovieBookingDemo ..> WeekendPricingStrategy
    BookingManager ..> SeatLockManager
    BookingManager ..> Show
    Show ..> Screen
    WeekendPricingStrategy ..> WeekdayPricingStrategy
    MovieBookingService ..> Show
```

### Rules and scope

A request succeeds only if every selected seat is available. At the deadline a hold expires. A confirmed booking occupies its seats until cancellation.

## Complexity and Trade-offs

Computing availability rebuilds a free set in O(S + H) time for S seats and H seats in active holds. Lazy cleanup avoids a background worker. Callers supply nondecreasing times.

## Extensions

Demand pricing, adjacent group holds, FIFO waitlist, refunds and late payment compensation.

Seat codes combine a row prefix and column number. Group lookup checks a row at a time. The first waiter keeps priority until enough contiguous seats exist.

## Concurrency and Thread Safety

The manager owns the seat lock table. It reserves the whole group under one lock. Payment runs outside that lock. On return it verifies the token and time again and reverses a late payment.

## Test Coverage

- **Behavior**  [`allOrNothing`](./src/test/java/com/systemdesign/lld/moviebooking/ShowtimeTest.java), [`expiration`](./src/test/java/com/systemdesign/lld/moviebooking/ShowtimeTest.java), [`expiredTokenCannotSellReassignedSeat`](./src/test/java/com/systemdesign/lld/moviebooking/ShowtimeTest.java), [`latePayment`](./src/test/java/com/systemdesign/lld/moviebooking/ShowtimeTest.java), [`refundAndDemand`](./src/test/java/com/systemdesign/lld/moviebooking/ShowtimeTest.java), [`movieToSeat`](./src/test/java/com/systemdesign/lld/moviebooking/ShowtimeTest.java)
- **Concurrency**  [`sameSeat`](./src/main/java/com/systemdesign/lld/moviebooking/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`BookingManager.java`](./src/main/java/com/systemdesign/lld/moviebooking/BookingManager.java)
- [`MovieBookingDemo.java`](./src/main/java/com/systemdesign/lld/moviebooking/MovieBookingDemo.java)
- [`MovieBookingService.java`](./src/main/java/com/systemdesign/lld/moviebooking/MovieBookingService.java)
- [`SeatLockManager.java`](./src/main/java/com/systemdesign/lld/moviebooking/SeatLockManager.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/moviebooking/concurrency/ConcurrencyDemo.java)

**enums**

- [`PaymentStatus.java`](./src/main/java/com/systemdesign/lld/moviebooking/enums/PaymentStatus.java)
- [`SeatStatus.java`](./src/main/java/com/systemdesign/lld/moviebooking/enums/SeatStatus.java)
- [`SeatType.java`](./src/main/java/com/systemdesign/lld/moviebooking/enums/SeatType.java)

**extensions**

- [`Hold.java`](./src/main/java/com/systemdesign/lld/moviebooking/extensions/Hold.java)

**models**

- [`Booking.java`](./src/main/java/com/systemdesign/lld/moviebooking/models/Booking.java)
- [`Cinema.java`](./src/main/java/com/systemdesign/lld/moviebooking/models/Cinema.java)
- [`City.java`](./src/main/java/com/systemdesign/lld/moviebooking/models/City.java)
- [`Movie.java`](./src/main/java/com/systemdesign/lld/moviebooking/models/Movie.java)
- [`Payment.java`](./src/main/java/com/systemdesign/lld/moviebooking/models/Payment.java)
- [`Screen.java`](./src/main/java/com/systemdesign/lld/moviebooking/models/Screen.java)
- [`Seat.java`](./src/main/java/com/systemdesign/lld/moviebooking/models/Seat.java)
- [`Show.java`](./src/main/java/com/systemdesign/lld/moviebooking/models/Show.java)
- [`User.java`](./src/main/java/com/systemdesign/lld/moviebooking/models/User.java)

**strategies/payment**

- [`CreditCardPaymentStrategy.java`](./src/main/java/com/systemdesign/lld/moviebooking/strategies/payment/CreditCardPaymentStrategy.java)
- [`PaymentStrategy.java`](./src/main/java/com/systemdesign/lld/moviebooking/strategies/payment/PaymentStrategy.java)

**strategies/pricing**

- [`PricingStrategy.java`](./src/main/java/com/systemdesign/lld/moviebooking/strategies/pricing/PricingStrategy.java)
- [`WeekdayPricingStrategy.java`](./src/main/java/com/systemdesign/lld/moviebooking/strategies/pricing/WeekdayPricingStrategy.java)
- [`WeekendPricingStrategy.java`](./src/main/java/com/systemdesign/lld/moviebooking/strategies/pricing/WeekendPricingStrategy.java)

**tests**

- [`ShowtimeTest.java`](./src/test/java/com/systemdesign/lld/moviebooking/ShowtimeTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.moviebooking.ShowtimeTest
java -cp out com.systemdesign.lld.moviebooking.MovieBookingDemo
java -cp out com.systemdesign.lld.moviebooking.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] allOrNothing
  [PASS] expiration
  [PASS] expiredTokenCannotSellReassignedSeat
  [PASS] latePayment
  [PASS] refundAndDemand
  [PASS] sameSeat
  [PASS] movieToSeat
Results: 7 passed, 0 failed
Group seats = [A1, A2, A3]
Verified sameSeat
```
