# Design Parking Lot

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Best fit, ticket lifecycle

Assign the smallest free spot that fits a vehicle and bill each started hour when its ticket is returned.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class ParkingLotDemo {
        +main()
    }
    class ParkingLot {
        +addSpot()
        +park()
        +leave()
    }
    class ParkingGarage {
        +add()
        +free()
        +enter()
        +exit()
    }
    class ParkingSpot {
        +fits()
    }
    class BestFitStrategy {
        +choose()
    }
    class VehicleSize
    class Tariff
    class ParkingFloor {
        +register()
    }
    ParkingLotDemo ..> ParkingLot
    ParkingLotDemo ..> ParkingGarage
    ParkingLotDemo ..> ParkingSpot
    ParkingLotDemo ..> BestFitStrategy
    ParkingLotDemo ..> VehicleSize
    ParkingLotDemo ..> Tariff
    ParkingLotDemo ..> ParkingFloor
    ParkingLot ..> ParkingSpot
    ParkingLot ..> VehicleSize
    ParkingGarage ..> ParkingLot
    ParkingGarage ..> VehicleSize
    ParkingGarage ..> Tariff
    ParkingSpot ..> VehicleSize
    BestFitStrategy ..> ParkingSpot
    ParkingFloor ..> ParkingLot
    ParkingFloor ..> ParkingSpot
```

### Rules and scope

Spot IDs can include floor numbers. A plate can hold one active ticket. The minimum charge is one hour, and even a fraction of the next hour rounds up.

## Complexity and Trade-offs

A synchronized O(S) scan over S spots makes allocation deterministic. Separate free sets by size would speed allocation while adding bookkeeping on exit.

## Extensions

EV-only bays, metered energy and occupancy-based surge pricing.

Rates are locked at entry. A scan chooses the smallest eligible bay. Charging uses whole metered units and is added once at exit.

## Concurrency and Thread Safety

A garage monitor covers availability, fee quotation and ticket closure. Each exit consumes the active ticket exactly once.

## Test Coverage

- **Behavior**  [`allocationAndBilling`](./src/test/java/com/systemdesign/lld/parkinglot/ParkingLotTest.java), [`raceForLastSpace`](./src/test/java/com/systemdesign/lld/parkinglot/ParkingLotTest.java), [`exactHour`](./src/test/java/com/systemdesign/lld/parkinglot/ParkingLotTest.java), [`evOnly`](./src/test/java/com/systemdesign/lld/parkinglot/ParkingLotTest.java), [`surge`](./src/test/java/com/systemdesign/lld/parkinglot/ParkingLotTest.java), [`policySelection`](./src/test/java/com/systemdesign/lld/parkinglot/ParkingLotTest.java)
- **Concurrency**  [`singleExit`](./src/main/java/com/systemdesign/lld/parkinglot/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`ParkingLot.java`](./src/main/java/com/systemdesign/lld/parkinglot/ParkingLot.java)
- [`ParkingLotDemo.java`](./src/main/java/com/systemdesign/lld/parkinglot/ParkingLotDemo.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/parkinglot/concurrency/ConcurrencyDemo.java)

**enums**

- [`VehicleSize.java`](./src/main/java/com/systemdesign/lld/parkinglot/enums/VehicleSize.java)

**exceptions**

- [`ParkingException.java`](./src/main/java/com/systemdesign/lld/parkinglot/exceptions/ParkingException.java)

**extensions**

- [`ParkingGarage.java`](./src/main/java/com/systemdesign/lld/parkinglot/extensions/ParkingGarage.java)
- [`Tariff.java`](./src/main/java/com/systemdesign/lld/parkinglot/extensions/Tariff.java)

**models**

- [`Bike.java`](./src/main/java/com/systemdesign/lld/parkinglot/models/Bike.java)
- [`Car.java`](./src/main/java/com/systemdesign/lld/parkinglot/models/Car.java)
- [`ParkingFloor.java`](./src/main/java/com/systemdesign/lld/parkinglot/models/ParkingFloor.java)
- [`ParkingSpot.java`](./src/main/java/com/systemdesign/lld/parkinglot/models/ParkingSpot.java)
- [`ParkingTicket.java`](./src/main/java/com/systemdesign/lld/parkinglot/models/ParkingTicket.java)
- [`Truck.java`](./src/main/java/com/systemdesign/lld/parkinglot/models/Truck.java)
- [`Vehicle.java`](./src/main/java/com/systemdesign/lld/parkinglot/models/Vehicle.java)

**strategies**

- [`BestFitStrategy.java`](./src/main/java/com/systemdesign/lld/parkinglot/strategies/BestFitStrategy.java)
- [`FeeStrategy.java`](./src/main/java/com/systemdesign/lld/parkinglot/strategies/FeeStrategy.java)
- [`FlatRateFeeStrategy.java`](./src/main/java/com/systemdesign/lld/parkinglot/strategies/FlatRateFeeStrategy.java)
- [`HourlyFeeStrategy.java`](./src/main/java/com/systemdesign/lld/parkinglot/strategies/HourlyFeeStrategy.java)
- [`NearestFirstStrategy.java`](./src/main/java/com/systemdesign/lld/parkinglot/strategies/NearestFirstStrategy.java)
- [`SpotAllocationStrategy.java`](./src/main/java/com/systemdesign/lld/parkinglot/strategies/SpotAllocationStrategy.java)
- [`VehicleBasedFeeStrategy.java`](./src/main/java/com/systemdesign/lld/parkinglot/strategies/VehicleBasedFeeStrategy.java)

**tests**

- [`ParkingLotTest.java`](./src/test/java/com/systemdesign/lld/parkinglot/ParkingLotTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.parkinglot.ParkingLotTest
java -cp out com.systemdesign.lld.parkinglot.ParkingLotDemo
java -cp out com.systemdesign.lld.parkinglot.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] allocationAndBilling
  [PASS] raceForLastSpace
  [PASS] exactHour
  [PASS] evOnly
  [PASS] surge
  [PASS] singleExit
  [PASS] policySelection
Results: 7 passed, 0 failed
First hour plus four charging units = 160
ParkingTicket[id=1, plate=C, spot=1-A, entered=1970-01-01T00:00:00Z]
Verified singleExit
```
