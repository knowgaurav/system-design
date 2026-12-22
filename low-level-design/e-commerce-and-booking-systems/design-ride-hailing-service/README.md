# Design Ride Hailing Service

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Nearest driver, trip lifecycle

Assign a free driver to a pickup, calculate a fare and track the trip through completion or cancellation.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class RideSharingServiceDemo {
        +main()
    }
    class RideSharingService {
        +online()
        +request()
        +update()
        +pricing()
    }
    class Location {
        +distance()
    }
    class Driver
    class Trip {
        +tripStatus()
    }
    class DriverMatchingStrategy
    class Rider
    class DriverStatus
    RideSharingServiceDemo ..> RideSharingService
    RideSharingServiceDemo ..> Location
    RideSharingService ..> Location
    RideSharingService ..> Trip
    RideSharingService ..> Rider
    Driver ..> Location
    Driver ..> DriverStatus
    Trip ..> Location
    DriverMatchingStrategy ..> Location
    DriverMatchingStrategy ..> Driver
    DriverMatchingStrategy ..> DriverStatus
```

### Rules and scope

Distance uses a rectangular grid. The default flat rate is 150 plus 25 per grid unit. Other policies can change this calculation. Cancelling before pickup releases the driver. Finishing also updates their location.

## Complexity and Trade-offs

Dispatch costs O(D) for D drivers. Scanning avoids maintaining a spatial index, but the model ignores road conditions and live location changes during a trip.

## Extensions

Dynamic surge, same-route ride pooling, driver feedback and trip observers.

Pooling matches identical endpoints with up to four riders. Fare shares distribute spare cents deterministically. Price changes affect new trips only.

## Concurrency and Thread Safety

The dispatcher assigns a driver and records the trip atomically. A shared ride adds a passenger only before pickup. Completion releases a driver once.

## Test Coverage

- **Behavior**  [`dispatch`](./src/test/java/com/systemdesign/lld/ridehailing/RideServiceTest.java), [`cancelBeforePickup`](./src/test/java/com/systemdesign/lld/ridehailing/RideServiceTest.java), [`driverRelocation`](./src/test/java/com/systemdesign/lld/ridehailing/RideServiceTest.java), [`sharedFare`](./src/test/java/com/systemdesign/lld/ridehailing/RideServiceTest.java), [`surge`](./src/test/java/com/systemdesign/lld/ridehailing/RideServiceTest.java), [`availableDriversOnly`](./src/test/java/com/systemdesign/lld/ridehailing/RideServiceTest.java)
- **Concurrency**  [`dispatchRace`](./src/main/java/com/systemdesign/lld/ridehailing/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`RideSharingService.java`](./src/main/java/com/systemdesign/lld/ridehailing/RideSharingService.java)
- [`RideSharingServiceDemo.java`](./src/main/java/com/systemdesign/lld/ridehailing/RideSharingServiceDemo.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/ridehailing/concurrency/ConcurrencyDemo.java)

**enums**

- [`DriverStatus.java`](./src/main/java/com/systemdesign/lld/ridehailing/enums/DriverStatus.java)
- [`RideType.java`](./src/main/java/com/systemdesign/lld/ridehailing/enums/RideType.java)
- [`TripStatus.java`](./src/main/java/com/systemdesign/lld/ridehailing/enums/TripStatus.java)

**models**

- [`Driver.java`](./src/main/java/com/systemdesign/lld/ridehailing/models/Driver.java)
- [`Location.java`](./src/main/java/com/systemdesign/lld/ridehailing/models/Location.java)
- [`Rider.java`](./src/main/java/com/systemdesign/lld/ridehailing/models/Rider.java)
- [`Trip.java`](./src/main/java/com/systemdesign/lld/ridehailing/models/Trip.java)
- [`User.java`](./src/main/java/com/systemdesign/lld/ridehailing/models/User.java)
- [`Vehicle.java`](./src/main/java/com/systemdesign/lld/ridehailing/models/Vehicle.java)

**observer**

- [`TripObserver.java`](./src/main/java/com/systemdesign/lld/ridehailing/observer/TripObserver.java)

**states**

- [`AssignedState.java`](./src/main/java/com/systemdesign/lld/ridehailing/states/AssignedState.java)
- [`CompletedState.java`](./src/main/java/com/systemdesign/lld/ridehailing/states/CompletedState.java)
- [`InProgressState.java`](./src/main/java/com/systemdesign/lld/ridehailing/states/InProgressState.java)
- [`RequestedState.java`](./src/main/java/com/systemdesign/lld/ridehailing/states/RequestedState.java)
- [`TripState.java`](./src/main/java/com/systemdesign/lld/ridehailing/states/TripState.java)

**strategies/matching**

- [`DriverMatchingStrategy.java`](./src/main/java/com/systemdesign/lld/ridehailing/strategies/matching/DriverMatchingStrategy.java)

**strategies/pricing**

- [`FlatRatePricingStrategy.java`](./src/main/java/com/systemdesign/lld/ridehailing/strategies/pricing/FlatRatePricingStrategy.java)
- [`PricingStrategy.java`](./src/main/java/com/systemdesign/lld/ridehailing/strategies/pricing/PricingStrategy.java)
- [`VehicleBasedPricingStrategy.java`](./src/main/java/com/systemdesign/lld/ridehailing/strategies/pricing/VehicleBasedPricingStrategy.java)

**tests**

- [`RideServiceTest.java`](./src/test/java/com/systemdesign/lld/ridehailing/RideServiceTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.ridehailing.RideServiceTest
java -cp out com.systemdesign.lld.ridehailing.RideSharingServiceDemo
java -cp out com.systemdesign.lld.ridehailing.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] dispatch
  [PASS] cancelBeforePickup
  [PASS] driverRelocation
  [PASS] sharedFare
  [PASS] surge
  [PASS] dispatchRace
  [PASS] availableDriversOnly
Results: 7 passed, 0 failed
Shared fare = 88 + 87
Verified dispatchRace
```
