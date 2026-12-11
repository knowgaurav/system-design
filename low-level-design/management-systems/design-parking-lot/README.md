# Design Parking Lot

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Spot allocation`, `Fee Strategy`, `Ticket lifecycle`

`ParkingLot` chooses a `ParkingSpot` through `SpotAllocationStrategy` and creates a `ParkingTicket`. `FeeStrategy` calculates the exit charge independently of the parking decision.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-parking-lot#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

> **Source note**  The 17 supporting types use package visibility, as in the editor. The inline listing marks them public.

**Walkthrough**  Two cars reach different gates with one suitable spot left. Both can see a vacancy, but only one may claim it and receive a ticket.

**Trace the demo** · [ParkingLotDemo](./src/main/java/com/systemdesign/lld/parkinglot/ParkingLotDemo.java)

Releasing the medium spot on floor one does not help a truck. After the last large spot on floor two is taken, another large vehicle receives an allocation error.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why are two strategies useful?** | `NearestFirstStrategy` selects a compatible spot. `HourlyFeeStrategy` or `FlatRateFeeStrategy` then computes the price without changing that choice. |
| **Where does vehicle size matter?** | Compare the size required by `Vehicle` with the available `ParkingSpot` before assignment. A nearby undersized spot is never a valid result. |
| **What prevents two exits on one ticket?** | Validate the active ticket, compute its charge and release its spot in one guarded operation. A repeat request must not free a newly assigned spot. |
| **What belongs on an EV parking bill?** | Keep parking duration and metered energy separate. Record the applicable surge rate so the final charge can be explained at exit. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class VehicleSize {
        <<enumeration>>
        SMALL
        MEDIUM
        LARGE
    }

    class Vehicle {
        <<abstract>>
        -String licensePlate
        -VehicleSize size
    }

    class Bike

    class Car

    class Truck

    class ParkingSpot {
        -String spotId
        -VehicleSize size
        -Vehicle parkedVehicle
        +isAvailable() boolean
        +parkVehicle(Vehicle)
        +unparkVehicle() Vehicle
    }

    class ParkingFloor {
        -int floorNumber
        -List~ParkingSpot~ spots
        +findAvailableSpot(VehicleSize) ParkingSpot
    }

    class ParkingTicket {
        -String ticketId
        -Vehicle vehicle
        -ParkingSpot spot
        -LocalDateTime entryTime
        -LocalDateTime exitTime
    }

    class FeeStrategy {
        <<interface>>
        +calculateFee(ParkingTicket) double
    }

    class HourlyFeeStrategy {
        -double ratePerHour
        +calculateFee(ParkingTicket) double
    }

    class FlatRateFeeStrategy {
        -double flatRate
        +calculateFee(ParkingTicket) double
    }

    class SpotAllocationStrategy {
        <<interface>>
        +findSpot(List~ParkingFloor~, VehicleSize) ParkingSpot
    }

    class NearestFirstStrategy {
        +findSpot(List~ParkingFloor~, VehicleSize) ParkingSpot
    }

    class ParkingLot {
        -ParkingLot instance
        -List~ParkingFloor~ floors
        -FeeStrategy feeStrategy
        -SpotAllocationStrategy allocationStrategy
        +getInstance() ParkingLot
        +parkVehicle(Vehicle) ParkingTicket
        +unparkVehicle(String) double
    }

    Vehicle <|-- Bike
    Vehicle <|-- Car
    Vehicle <|-- Truck
    Vehicle --> VehicleSize
    ParkingSpot --> VehicleSize
    ParkingSpot --> Vehicle
    ParkingFloor *-- ParkingSpot
    ParkingTicket --> Vehicle
    ParkingTicket --> ParkingSpot
    FeeStrategy <|.. HourlyFeeStrategy
    FeeStrategy <|.. FlatRateFeeStrategy
    SpotAllocationStrategy <|.. NearestFirstStrategy
    ParkingLot *-- ParkingFloor
    ParkingLot --> FeeStrategy
    ParkingLot --> SpotAllocationStrategy
    ParkingLot --> ParkingTicket
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Find a spot | $O(S)$ | $O(1)$ | Scan up to S spots in allocation order. |
| Calculate a flat fee | $O(1)$ | $O(1)$ | One policy invocation for a known ticket. |

---

## Project Layout

```text
design-parking-lot/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/parkinglot/
    │   ├── enums/
    │   │   └── VehicleSize.java              # SMALL, MEDIUM, LARGE
    │   ├── exceptions/
    │   │   └── ParkingException.java         # Allocation and ticket errors
    │   ├── models/
    │   │   ├── Bike.java                     # Specializes Vehicle
    │   │   ├── Car.java                      # Specializes Vehicle
    │   │   ├── ParkingFloor.java             # initializeSpots(), findAvailableSpot()
    │   │   ├── ParkingSpot.java              # canFitVehicle(), parkVehicle()
    │   │   ├── ParkingTicket.java            # ticketId, vehicle, spot, entryTime
    │   │   ├── Truck.java                    # Specializes Vehicle
    │   │   └── Vehicle.java                  # licensePlate, size
    │   ├── strategies/
    │   │   ├── BestFitStrategy.java          # SpotAllocationStrategy · findSpot()
    │   │   ├── FeeStrategy.java              # calculateFee()
    │   │   ├── FlatRateFeeStrategy.java      # FeeStrategy · calculateFee()
    │   │   ├── HourlyFeeStrategy.java        # FeeStrategy · calculateFee()
    │   │   ├── NearestFirstStrategy.java     # SpotAllocationStrategy · findSpot()
    │   │   ├── SpotAllocationStrategy.java   # Choose a compatible spot
    │   │   └── VehicleBasedFeeStrategy.java  # FeeStrategy · calculateFee()
    │   ├── ParkingLot.java                   # initialize(), parkVehicle()
    │   └── ParkingLotDemo.java               # Run the course scenarios
    └── test/java/com/systemdesign/lld/parkinglot/
        └── ParkingLotTest.java               # Spot sizing and release
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `enums` | [VehicleSize.java](./src/main/java/com/systemdesign/lld/parkinglot/enums/VehicleSize.java) |
| `exceptions` | [ParkingException.java](./src/main/java/com/systemdesign/lld/parkinglot/exceptions/ParkingException.java) |
| `models` | [Bike.java](./src/main/java/com/systemdesign/lld/parkinglot/models/Bike.java) · [Car.java](./src/main/java/com/systemdesign/lld/parkinglot/models/Car.java) · [ParkingFloor.java](./src/main/java/com/systemdesign/lld/parkinglot/models/ParkingFloor.java) · [ParkingSpot.java](./src/main/java/com/systemdesign/lld/parkinglot/models/ParkingSpot.java) · [ParkingTicket.java](./src/main/java/com/systemdesign/lld/parkinglot/models/ParkingTicket.java) · [Truck.java](./src/main/java/com/systemdesign/lld/parkinglot/models/Truck.java) · [Vehicle.java](./src/main/java/com/systemdesign/lld/parkinglot/models/Vehicle.java) |
| `strategies` | [BestFitStrategy.java](./src/main/java/com/systemdesign/lld/parkinglot/strategies/BestFitStrategy.java) · [FeeStrategy.java](./src/main/java/com/systemdesign/lld/parkinglot/strategies/FeeStrategy.java) · [FlatRateFeeStrategy.java](./src/main/java/com/systemdesign/lld/parkinglot/strategies/FlatRateFeeStrategy.java) · [HourlyFeeStrategy.java](./src/main/java/com/systemdesign/lld/parkinglot/strategies/HourlyFeeStrategy.java) · [NearestFirstStrategy.java](./src/main/java/com/systemdesign/lld/parkinglot/strategies/NearestFirstStrategy.java) · [SpotAllocationStrategy.java](./src/main/java/com/systemdesign/lld/parkinglot/strategies/SpotAllocationStrategy.java) · [VehicleBasedFeeStrategy.java](./src/main/java/com/systemdesign/lld/parkinglot/strategies/VehicleBasedFeeStrategy.java) |
| Main | [ParkingLot.java](./src/main/java/com/systemdesign/lld/parkinglot/ParkingLot.java) · [ParkingLotDemo.java](./src/main/java/com/systemdesign/lld/parkinglot/ParkingLotDemo.java) |
| Local test | [ParkingLotTest.java](./src/test/java/com/systemdesign/lld/parkinglot/ParkingLotTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-parking-lot#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-parking-lot#5-run-and-test)

From this folder, run the local check for **spot sizing and release** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.parkinglot.ParkingLotTest
java -cp "$classes" com.systemdesign.lld.parkinglot.ParkingLotDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Spot sizing and release

===== PARKING AVAILABILITY =====
Floor 1: SMALL=2, MEDIUM=2, LARGE=1
Floor 2: SMALL=1, MEDIUM=1, LARGE=1
================================

========== SCENARIO 1: Park Vehicles (Nearest First) ==========
Parked Bike[KA-01-1111] at spot F1-S001. Ticket: b220f0ef
Parked Car[KA-02-2222] at spot F1-M001. Ticket: 21b0df0c
Parked Truck[KA-03-3333] at spot F1-L001. Ticket: 9c01fdd4

===== PARKING AVAILABILITY =====
Floor 1: SMALL=1, MEDIUM=1, LARGE=0
Floor 2: SMALL=1, MEDIUM=1, LARGE=1
================================

========== SCENARIO 2: Park With Best Fit ==========
Parked Car[KA-04-4444] at spot F1-M002. Ticket: e128bcb7

========== SCENARIO 3: Unpark Vehicles ==========
Unparked Bike[KA-01-1111] from spot F1-S001. Fee: $10.00
Unparked Car[KA-02-2222] from spot F1-M001. Fee: $10.00

===== PARKING AVAILABILITY =====
Floor 1: SMALL=2, MEDIUM=1, LARGE=0
Floor 2: SMALL=1, MEDIUM=1, LARGE=1
================================

========== SCENARIO 4: No Spot Available ==========
Parked Truck[KA-05-5555] at spot F2-L001. Ticket: 8d508b13
Caught expected error: No available spot for vehicle size: LARGE
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-parking-lot#6-concurrency-and-thread-safety)

A candidate spot can become occupied during allocation. `ParkingSpot` guards the claim and release. Keep ticket creation consistent with the successful claim.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
public synchronized void parkVehicle(Vehicle vehicle) {
    if (!isAvailable()) {
        throw new ParkingException("Spot " + spotId + " is already occupied");
    }

    this.parkedVehicle = vehicle;
}
```

```java
public double unparkVehicle(String ticketId) {

    ParkingTicket ticket = activeTickets.remove(ticketId);
    if (ticket == null) {
        throw new ParkingException("Invalid ticket: " + ticketId);
    }
    ticket.setExitTime(java.time.LocalDateTime.now());
    double fee = feeStrategy.calculateFee(ticket);
    ticket.getSpot().unparkVehicle();
    return fee;
}
```

```java
public class ParkingSpot {

    private volatile Vehicle parkedVehicle;

    public boolean isAvailable() {
        return parkedVehicle == null;
    }

}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-parking-lot#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>EV Charging Spots</summary>

```java
public class EvPreferringStrategy implements SpotAllocationStrategy {
    @Override
    public ParkingSpot findSpot(List<ParkingFloor> floors, VehicleSize size) {

        for (ParkingFloor floor : floors) {
            for (ParkingSpot spot : floor.getSpots()) {
                if (spot.isAvailable() && spot.canFitVehicle(size) && spot.hasCharger()) {
                    return spot;
                }
            }
        }

        for (ParkingFloor floor : floors) {
            ParkingSpot spot = floor.findAvailableSpot(size);
            if (spot != null) return spot;
        }
        return null;
    }
}
```

</details>

<details>
<summary>Dynamic Surge Pricing</summary>

```java
public class SurgeFeeStrategy implements FeeStrategy {
    private final FeeStrategy base;
    private final Supplier<Double> occupancyRatio;

    public SurgeFeeStrategy(FeeStrategy base, Supplier<Double> occupancyRatio) {
        this.base = base;
        this.occupancyRatio = occupancyRatio;
    }

    @Override
    public double calculateFee(ParkingTicket ticket) {
        double multiplier = occupancyRatio.get() > 0.8 ? 1.5 : 1.0;
        return base.calculateFee(ticket) * multiplier;
    }
}
```

</details>
