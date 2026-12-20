# Design Car Rental System

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Deferred vehicle assignment`, `Strategy`, `Observer`, `Reservation lifecycle`

`CarRentalSystem` reserves a vehicle category. It assigns a particular `Vehicle` at pickup and creates a `Bill` at return. `PricingStrategy` calculates the rental charge while `RentalObserver` receives lifecycle events.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.2 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-car-rental-system#3-2-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

> **Source note**  The Java example clamps rental days to at least one. The local version computes that value in a single assignment so the equipment-pricing lambda can capture it.

**Walkthrough**  Two customers with confirmed SUV reservations reach the same counter. Only one SUV remains. Selecting it, marking it rented and activating the reservation must succeed together for one customer.

**Trace the demo** · [CarRentalDemo](./src/main/java/com/systemdesign/lld/carrental/CarRentalDemo.java)

Alice’s three days at 40 cost 120, plus 30 for equipment. Bob’s weekend example separates a 225 base charge, 36 for extras and a 50 late fee.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why assign a vehicle at pickup?** | The reservation captures the requested type and locations. Leaving `assignedVehicle` open lets the rental desk use an eligible car available at pickup. |
| **What changes at return?** | Complete the active reservation, update the car’s status and location, and include the base cost, equipment and late fee in the bill. A concurrent pickup must see a consistent fleet. |
| **Where do weekend prices and invoices belong?** | `WeekendPricingStrategy` changes the price calculation. `InvoiceObserver` consumes the return event with its reservation and bill. Sending an invoice should never allocate another vehicle. |
| **How do you transfer a car between branches?** | Confirm that it is free for transfer and update both location inventories together. A pickup should never find the same vehicle at two branches. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class VehicleType {
        <<enumeration>>
        ECONOMY
        COMPACT
        SUV
        LUXURY
        VAN
    }

    class VehicleStatus {
        <<enumeration>>
        AVAILABLE
        RESERVED
        RENTED
        UNDER_MAINTENANCE
    }

    class ReservationStatus {
        <<enumeration>>
        CONFIRMED
        ACTIVE
        COMPLETED
        CANCELLED
    }

    class PaymentMethod {
        <<enumeration>>
        CREDIT_CARD
        DEBIT_CARD
        CASH
    }

    class EquipmentType {
        <<enumeration>>
        GPS
        CHILD_SEAT
        INSURANCE
    }

    class CarRentalException {
        +CarRentalException(String message)
    }

    class Customer {
        -String id
        -String name
        -String email
        -String drivingLicense
    }

    class Location {
        -String id
        -String name
        -String address
    }

    class Vehicle {
        -String id
        -String licensePlate
        -VehicleType vehicleType
        -double dailyRate
        -VehicleStatus status
        -String locationId
    }

    class Equipment {
        -EquipmentType type
        -double dailyRate
    }

    class Reservation {
        -String id
        -Customer customer
        -VehicleType vehicleType
        -String pickupLocationId
        -String returnLocationId
        -Vehicle assignedVehicle
        -List~Equipment~ equipment
        -ReservationStatus status
        +assignVehicle(Vehicle vehicle)
        +activate()
        +complete(double totalCost)
        +cancel()
    }

    class Bill {
        -Reservation reservation
        -double baseCost
        -double equipmentCost
        -double lateFee
        -double totalCost
    }

    class PricingStrategy {
        <<interface>>
        +calculateCost(double dailyRate, int days) double
    }

    class RentalObserver {
        <<interface>>
        +onReservationCreated(Reservation reservation)
        +onVehiclePickedUp(Reservation reservation)
        +onVehicleReturned(Reservation reservation, Bill bill)
    }

    class StandardPricingStrategy {
        +calculateCost(double dailyRate, int days) double
    }

    class WeekendPricingStrategy {
        -double weekendMultiplier
        +calculateCost(double dailyRate, int days) double
    }

    class EmailNotificationObserver {
        +onReservationCreated(Reservation reservation)
        +onVehiclePickedUp(Reservation reservation)
        +onVehicleReturned(Reservation reservation, Bill bill)
    }

    class InvoiceObserver {
        +onReservationCreated(Reservation reservation)
        +onVehiclePickedUp(Reservation reservation)
        +onVehicleReturned(Reservation reservation, Bill bill)
    }

    class CarRentalSystem {
        -CarRentalSystem instance
        -Map~String, Location~ locations
        -Map~String, Vehicle~ vehicles
        -Map~String, Reservation~ reservations
        -Map#60;String, List#60;Vehicle#62;#62; locationVehicles
        -List~RentalObserver~ observers
        -PricingStrategy pricingStrategy
        +getInstance() CarRentalSystem
        +addLocation(Location location)
        +addVehicle(Vehicle vehicle)
        +makeReservation(...) Reservation
        +pickupVehicle(String reservationId) Vehicle
        +returnVehicle(...) Bill
        +cancelReservation(String reservationId)
    }

    Vehicle --> VehicleType : categorized by
    Vehicle --> VehicleStatus : tracks
    Reservation --> ReservationStatus : tracks
    Reservation --> VehicleType : requests
    Equipment --> EquipmentType : categorized by
    Reservation --> Customer : booked by
    Reservation --> Vehicle : assigned
    Reservation --> Equipment : includes
    Bill --> Reservation : charges for
    PricingStrategy <|.. StandardPricingStrategy
    PricingStrategy <|.. WeekendPricingStrategy
    RentalObserver <|.. EmailNotificationObserver
    RentalObserver <|.. InvoiceObserver
    CarRentalSystem *-- Location : manages
    CarRentalSystem *-- Vehicle : manages
    CarRentalSystem *-- Reservation : creates
    CarRentalSystem --> PricingStrategy : uses
    CarRentalSystem --> RentalObserver : notifies
    CarRentalSystem --> CarRentalException : throws
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Look up reservation | $O(1)$ | $O(1)$ | Expected with the reservation ID map. |
| Find an eligible car | $O(V)$ | $O(1)$ | Scan up to V vehicles at the pickup location. |
| Sum equipment fees | $O(E)$ | $O(1)$ | Visit E selected items and accumulate their charges. |

---

## Project Layout

```text
design-car-rental-system/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/carrental/
    │   ├── enums/
    │   │   ├── EquipmentType.java              # GPS, CHILD_SEAT, INSURANCE
    │   │   ├── PaymentMethod.java              # CREDIT_CARD, DEBIT_CARD, CASH
    │   │   ├── ReservationStatus.java          # CONFIRMED, ACTIVE, COMPLETED, CANCELLED
    │   │   ├── VehicleStatus.java              # AVAILABLE, RESERVED, RENTED, UNDER_MAINTENANCE
    │   │   └── VehicleType.java                # ECONOMY, COMPACT, SUV, LUXURY …
    │   ├── exceptions/
    │   │   └── CarRentalException.java         # Reservation and vehicle errors
    │   ├── models/
    │   │   ├── Bill.java                       # Rental, equipment and late charges
    │   │   ├── Customer.java                   # id, name, email, drivingLicense
    │   │   ├── Equipment.java                  # type, dailyRate
    │   │   ├── Location.java                   # id, name, address
    │   │   ├── Reservation.java                # Rental dates, vehicle type and assignment
    │   │   └── Vehicle.java                    # id, licensePlate, vehicleType, dailyRate
    │   ├── observers/
    │   │   ├── EmailNotificationObserver.java  # onReservationCreated(), onVehiclePickedUp()
    │   │   ├── InvoiceObserver.java            # onReservationCreated(), onVehiclePickedUp()
    │   │   └── RentalObserver.java             # onReservationCreated(), onVehiclePickedUp()
    │   ├── strategies/
    │   │   ├── PricingStrategy.java            # Rental price calculation
    │   │   ├── StandardPricingStrategy.java    # PricingStrategy · calculateCost()
    │   │   └── WeekendPricingStrategy.java     # PricingStrategy · calculateCost()
    │   ├── CarRentalDemo.java                  # Run the course scenarios
    │   └── CarRentalSystem.java                # Reserve by type and assign at pickup
    └── test/java/com/systemdesign/lld/carrental/
        └── CarRentalTest.java                  # Base rate and weekend multiplier
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `enums` | [EquipmentType.java](./src/main/java/com/systemdesign/lld/carrental/enums/EquipmentType.java) · [PaymentMethod.java](./src/main/java/com/systemdesign/lld/carrental/enums/PaymentMethod.java) · [ReservationStatus.java](./src/main/java/com/systemdesign/lld/carrental/enums/ReservationStatus.java) · [VehicleStatus.java](./src/main/java/com/systemdesign/lld/carrental/enums/VehicleStatus.java) · [VehicleType.java](./src/main/java/com/systemdesign/lld/carrental/enums/VehicleType.java) |
| `exceptions` | [CarRentalException.java](./src/main/java/com/systemdesign/lld/carrental/exceptions/CarRentalException.java) |
| `models` | [Bill.java](./src/main/java/com/systemdesign/lld/carrental/models/Bill.java) · [Customer.java](./src/main/java/com/systemdesign/lld/carrental/models/Customer.java) · [Equipment.java](./src/main/java/com/systemdesign/lld/carrental/models/Equipment.java) · [Location.java](./src/main/java/com/systemdesign/lld/carrental/models/Location.java) · [Reservation.java](./src/main/java/com/systemdesign/lld/carrental/models/Reservation.java) · [Vehicle.java](./src/main/java/com/systemdesign/lld/carrental/models/Vehicle.java) |
| `observers` | [EmailNotificationObserver.java](./src/main/java/com/systemdesign/lld/carrental/observers/EmailNotificationObserver.java) · [InvoiceObserver.java](./src/main/java/com/systemdesign/lld/carrental/observers/InvoiceObserver.java) · [RentalObserver.java](./src/main/java/com/systemdesign/lld/carrental/observers/RentalObserver.java) |
| `strategies` | [PricingStrategy.java](./src/main/java/com/systemdesign/lld/carrental/strategies/PricingStrategy.java) · [StandardPricingStrategy.java](./src/main/java/com/systemdesign/lld/carrental/strategies/StandardPricingStrategy.java) · [WeekendPricingStrategy.java](./src/main/java/com/systemdesign/lld/carrental/strategies/WeekendPricingStrategy.java) |
| Main | [CarRentalDemo.java](./src/main/java/com/systemdesign/lld/carrental/CarRentalDemo.java) · [CarRentalSystem.java](./src/main/java/com/systemdesign/lld/carrental/CarRentalSystem.java) |
| Local test | [CarRentalTest.java](./src/test/java/com/systemdesign/lld/carrental/CarRentalTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-car-rental-system#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-car-rental-system#5-run-and-test)

From this folder, run the local check for **base rate and weekend multiplier** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.carrental.CarRentalTest
java -cp "$classes" com.systemdesign.lld.carrental.CarRentalDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Base rate and weekend multiplier

========== SCENARIO 1: Reserve + Pickup (Standard Pricing) ==========
[Email] Reservation confirmed: RES-1 for Alice - ECONOMY (2025-03-10 to 2025-03-13)
Reserved: Reservation{id=RES-1, customer=Alice, type=ECONOMY, status=CONFIRMED}
[Email] Vehicle picked up: Alice picked up ABC-1234 (ECONOMY)
Picked up: Vehicle{id=V1, plate=ABC-1234, type=ECONOMY, rate=$40.0/day}

========== SCENARIO 2: Return On Time ==========
[Email] Vehicle returned: Alice returned ABC-1234. Total: $150.00
[Invoice] Invoice generated for RES-1: Base=$120.00, Equipment=$30.00, Late Fee=$0.00, Total=$150.00
Bill: Bill{base=$120.00, equipment=$30.00, lateFee=$0.00, total=$150.00}

========== SCENARIO 3: Reserve with Weekend Pricing ==========
[Email] Reservation confirmed: RES-2 for Bob - SUV (2025-03-15 to 2025-03-17)
Reserved: Reservation{id=RES-2, customer=Bob, type=SUV, status=CONFIRMED}
[Email] Vehicle picked up: Bob picked up GHI-9012 (SUV)
Picked up: Vehicle{id=V3, plate=GHI-9012, type=SUV, rate=$75.0/day}

========== SCENARIO 4: Late Return (1 day late) ==========
[Email] Vehicle returned: Bob returned GHI-9012. Total: $311.00
[Invoice] Invoice generated for RES-2: Base=$225.00, Equipment=$36.00, Late Fee=$50.00, Total=$311.00
Bill: Bill{base=$225.00, equipment=$36.00, lateFee=$50.00, total=$311.00}

========== SCENARIO 5: Cancel Reservation ==========
[Email] Reservation confirmed: RES-3 for Alice - LUXURY (2025-04-01 to 2025-04-05)
Reserved: Reservation{id=RES-3, customer=Alice, type=LUXURY, status=CONFIRMED}
Cancelled. Status: CANCELLED
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-car-rental-system#6-concurrency-and-thread-safety)

`makeReservation`, `pickupVehicle` and `returnVehicle` synchronize on the rental system. Two pickups cannot claim the same vehicle through those methods. This also serializes unrelated locations.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
public synchronized Vehicle pickupVehicle(String reservationId) {
    Reservation reservation = reservations.get(reservationId);

    Vehicle vehicle = vehiclesAtLocation.stream()
        .filter(v -> v.getVehicleType() == reservation.getVehicleType()
            && v.getStatus() == VehicleStatus.AVAILABLE)
        .findFirst()
        .orElseThrow(() -> new CarRentalException("No available vehicle"));

    vehicle.setStatus(VehicleStatus.RENTED);
    reservation.assignVehicle(vehicle);
    reservation.activate();
    notifyVehiclePickedUp(reservation);
    return vehicle;
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-car-rental-system#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Loyalty/Rewards Program</summary>

```java
enum LoyaltyTier {
    BRONZE(0.05),
    SILVER(0.10),
    GOLD(0.15);

    private final double discount;

    LoyaltyTier(double discount) { this.discount = discount; }
    public double getDiscount() { return discount; }
}
```

```java
class LoyaltyPricingStrategy implements PricingStrategy {
    private final PricingStrategy baseStrategy;
    private final LoyaltyTier tier;

    public LoyaltyPricingStrategy(PricingStrategy baseStrategy, LoyaltyTier tier) {
        this.baseStrategy = baseStrategy;
        this.tier = tier;
    }

    @Override
    public double calculateCost(double dailyRate, int days) {
        double baseCost = baseStrategy.calculateCost(dailyRate, days);
        return baseCost * (1 - tier.getDiscount());
    }
}
```

</details>

<details>
<summary>Vehicle Damage Tracking</summary>

```java
enum DamageLevel {
    NONE, MINOR, MODERATE, SEVERE
}
```

```java
class DamageReport {
    private final String vehicleId;
    private final String reservationId;
    private final DamageLevel levelAtPickup;
    private final DamageLevel levelAtReturn;
    private final String notes;

    public DamageReport(String vehicleId, String reservationId,
                        DamageLevel levelAtPickup, DamageLevel levelAtReturn,
                        String notes) {
        this.vehicleId = vehicleId;
        this.reservationId = reservationId;
        this.levelAtPickup = levelAtPickup;
        this.levelAtReturn = levelAtReturn;
        this.notes = notes;
    }

    public boolean hasNewDamage() {
        return levelAtReturn.ordinal() > levelAtPickup.ordinal();
    }
}
```

</details>

<details>
<summary>Dynamic/Surge Pricing</summary>

```java
class SurgePricingStrategy implements PricingStrategy {
    private final double surgeMultiplier;

    public SurgePricingStrategy(double surgeMultiplier) {
        this.surgeMultiplier = surgeMultiplier;
    }

    @Override
    public double calculateCost(double dailyRate, int days) {
        return dailyRate * days * surgeMultiplier;
    }
}
```

</details>

<details>
<summary>Fleet Transfer Between Locations</summary>

```java
public synchronized void transferVehicle(String vehicleId,
        String fromLocationId, String toLocationId) {
    Vehicle vehicle = vehicles.get(vehicleId);
    if (vehicle == null) {
        throw new CarRentalException("Vehicle not found: " + vehicleId);
    }
    if (vehicle.getStatus() != VehicleStatus.AVAILABLE) {
        throw new CarRentalException(
            "Can only transfer AVAILABLE vehicles. Current: " + vehicle.getStatus());
    }

    locationVehicles.get(fromLocationId).remove(vehicle);
    vehicle.setLocationId(toLocationId);
    locationVehicles.computeIfAbsent(toLocationId,
        k -> new ArrayList<>()).add(vehicle);
}
```

</details>
