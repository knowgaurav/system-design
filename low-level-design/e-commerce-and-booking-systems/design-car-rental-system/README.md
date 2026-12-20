# Design Car Rental System

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Date intervals, rental pricing

Find available vehicles and reserve one at its daily rate. A driver can cancel their own booking.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class CarRentalDemo {
        +main()
    }
    class CarRentalSystem {
        +register()
        +available()
        +book()
        +cancel()
    }
    class Bill {
        +total()
    }
    class Location
    class InvoiceObserver {
        +onEvent()
    }
    class EmailNotificationObserver {
        +onEvent()
    }
    class Equipment
    class ReservationStatus
    CarRentalDemo ..> CarRentalSystem
    CarRentalDemo ..> Location
    CarRentalSystem ..> Bill
    CarRentalSystem ..> Location
    CarRentalSystem ..> ReservationStatus
    Bill ..> Equipment
    InvoiceObserver ..> Bill
    EmailNotificationObserver ..> Bill
```

### Rules and scope

Rental periods include the pickup date and exclude the return date. Adjacent bookings are allowed. Billing uses the number of calendar days.

## Complexity and Trade-offs

A query scans R rentals and C cars in O(R + C). A calendar per vehicle would speed individual lookups while complicating fleet-wide searches.

## Extensions

Location transfers, pickup and return, damage reports, reward points and surge pricing.

A booking snapshots its rate and surge factor. Points are based on rental charges only. Transfers require an unreserved vehicle and damage charges are itemized separately.

## Concurrency and Thread Safety

One fleet lock protects reservations, pickups, location changes and returns. A checked-out car cannot be picked up again or transferred mid-rental. Return listeners run after checkout state is committed.

## Test Coverage

- **Behavior**  [`dateBoundaries`](./src/test/java/com/systemdesign/lld/carrental/CarRentalTest.java), [`cancellation`](./src/test/java/com/systemdesign/lld/carrental/CarRentalTest.java), [`overlapFromBothSides`](./src/test/java/com/systemdesign/lld/carrental/CarRentalTest.java), [`transferAndDamage`](./src/test/java/com/systemdesign/lld/carrental/CarRentalTest.java), [`surge`](./src/test/java/com/systemdesign/lld/carrental/CarRentalTest.java), [`invoiceAndReturn`](./src/test/java/com/systemdesign/lld/carrental/CarRentalTest.java)
- **Concurrency**  [`onePickup`](./src/main/java/com/systemdesign/lld/carrental/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`CarRentalDemo.java`](./src/main/java/com/systemdesign/lld/carrental/CarRentalDemo.java)
- [`CarRentalSystem.java`](./src/main/java/com/systemdesign/lld/carrental/CarRentalSystem.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/carrental/concurrency/ConcurrencyDemo.java)

**enums**

- [`EquipmentType.java`](./src/main/java/com/systemdesign/lld/carrental/enums/EquipmentType.java)
- [`PaymentMethod.java`](./src/main/java/com/systemdesign/lld/carrental/enums/PaymentMethod.java)
- [`ReservationStatus.java`](./src/main/java/com/systemdesign/lld/carrental/enums/ReservationStatus.java)
- [`VehicleStatus.java`](./src/main/java/com/systemdesign/lld/carrental/enums/VehicleStatus.java)
- [`VehicleType.java`](./src/main/java/com/systemdesign/lld/carrental/enums/VehicleType.java)

**exceptions**

- [`CarRentalException.java`](./src/main/java/com/systemdesign/lld/carrental/exceptions/CarRentalException.java)

**models**

- [`Bill.java`](./src/main/java/com/systemdesign/lld/carrental/models/Bill.java)
- [`Customer.java`](./src/main/java/com/systemdesign/lld/carrental/models/Customer.java)
- [`Equipment.java`](./src/main/java/com/systemdesign/lld/carrental/models/Equipment.java)
- [`Location.java`](./src/main/java/com/systemdesign/lld/carrental/models/Location.java)
- [`Reservation.java`](./src/main/java/com/systemdesign/lld/carrental/models/Reservation.java)
- [`Vehicle.java`](./src/main/java/com/systemdesign/lld/carrental/models/Vehicle.java)

**observers**

- [`EmailNotificationObserver.java`](./src/main/java/com/systemdesign/lld/carrental/observers/EmailNotificationObserver.java)
- [`InvoiceObserver.java`](./src/main/java/com/systemdesign/lld/carrental/observers/InvoiceObserver.java)
- [`RentalObserver.java`](./src/main/java/com/systemdesign/lld/carrental/observers/RentalObserver.java)

**strategies**

- [`PricingStrategy.java`](./src/main/java/com/systemdesign/lld/carrental/strategies/PricingStrategy.java)
- [`StandardPricingStrategy.java`](./src/main/java/com/systemdesign/lld/carrental/strategies/StandardPricingStrategy.java)
- [`WeekendPricingStrategy.java`](./src/main/java/com/systemdesign/lld/carrental/strategies/WeekendPricingStrategy.java)

**tests**

- [`CarRentalTest.java`](./src/test/java/com/systemdesign/lld/carrental/CarRentalTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.carrental.CarRentalTest
java -cp out com.systemdesign.lld.carrental.CarRentalDemo
java -cp out com.systemdesign.lld.carrental.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] dateBoundaries
  [PASS] cancellation
  [PASS] overlapFromBothSides
  [PASS] transferAndDamage
  [PASS] surge
  [PASS] onePickup
  [PASS] invoiceAndReturn
Results: 7 passed, 0 failed
Bill[rental=2000, damage=200]
20
Verified onePickup
```
