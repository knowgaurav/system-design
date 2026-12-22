# Design Ride Hailing Service

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Driver matching`, `Trip State`, `Fare Strategy`, `Observer`

`RideSharingService` coordinates riders, drivers and trips. `TripBuilder` collects the request. `DriverMatchingStrategy` selects a driver, `PricingStrategy` calculates the fare and `TripState` controls the legal sequence of actions.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-uber#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  A rider requests a trip. Assigning a driver changes the trip from requested to assigned. Only an assigned trip can start. Ending it completes the trip and frees the driver.

**Trace the demo** · [RideSharingServiceDemo](./src/main/java/com/systemdesign/lld/ridehailing/RideSharingServiceDemo.java)

Follow the accepted trip through its completion notification. Charlie then becomes available for matching again.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why separate a match from an assignment?** | A match is a candidate based on current availability. Another request may claim the driver before acceptance. Recheck the driver and trip together when finalizing the assignment. |
| **How do vehicle-based fares fit?** | `VehicleBasedPricingStrategy` can use vehicle-specific pricing while `FlatRatePricingStrategy` provides an alternative. Neither decides which trips may start. |
| **What changes for pooling?** | A second rider must fit the route and remaining capacity. Update the group of riders atomically so two requests cannot take the same last seat. |
| **How should you apply surge pricing?** | Calculate the adjustment from demand and available supply when quoting a new ride. Preserve the accepted amount for the ongoing trip. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class RideType {
        <<enumeration>>
        SEDAN
        SUV
        AUTO
    }

    class DriverStatus {
        <<enumeration>>
        ONLINE
        IN_TRIP
        OFFLINE
    }

    class TripStatus {
        <<enumeration>>
        REQUESTED
        ASSIGNED
        IN_PROGRESS
        COMPLETED
        CANCELLED
    }

    class Location {
        -double latitude
        -double longitude
        +distanceTo(Location other) double
    }

    class Vehicle {
        -String licenseNumber
        -String model
        -RideType type
    }

    class TripObserver {
        <<interface>>
        +onUpdate(Trip trip) void
    }

    class User {
        <<abstract>>
        -String id
        -String name
        -String contact
        -List~Trip~ tripHistory
        +addTripToHistory(Trip trip) void
        +onUpdate(Trip trip) void
    }

    class Rider {
        +onUpdate(Trip trip) void
    }

    class Driver {
        -Vehicle vehicle
        -Location currentLocation
        -DriverStatus status
        +onUpdate(Trip trip) void
    }

    class TripState {
        <<interface>>
        +getStatus() TripStatus
        +assign(Trip trip, Driver driver) void
        +start(Trip trip) void
        +end(Trip trip) void
    }

    class RequestedState

    class AssignedState

    class InProgressState

    class CompletedState

    class Trip {
        -String id
        -Rider rider
        -Driver driver
        -Location pickupLocation
        -Location dropoffLocation
        -double fare
        -TripState currentState
        -List~TripObserver~ observers
        +addObserver(TripObserver observer) void
        +assignDriver(Driver driver) void
        +startTrip() void
        +endTrip() void
        +setState(TripState state) void
    }

    class TripBuilder {
        +withRider(Rider rider) TripBuilder
        +withPickupLocation(Location pickupLocation) TripBuilder
        +withDropoffLocation(Location dropoffLocation) TripBuilder
        +withFare(double fare) TripBuilder
        +build() Trip
    }

    class DriverMatchingStrategy {
        <<interface>>
        +findDrivers(List~Driver~ allDrivers, Location pickupLocation, RideType rideType) List~Driver~
    }

    class NearestDriverMatchingStrategy

    class PricingStrategy {
        <<interface>>
        +calculateFare(Location pickup, Location dropoff, RideType rideType) double
    }

    class FlatRatePricingStrategy

    class VehicleBasedPricingStrategy

    class RideSharingService {
        -RideSharingService instance
        -Map~String, Rider~ riders
        -Map~String, Driver~ drivers
        -Map~String, Trip~ trips
        -PricingStrategy pricingStrategy
        -DriverMatchingStrategy driverMatchingStrategy
        +getInstance() RideSharingService
        +registerRider(String name, String contact) Rider
        +registerDriver(String name, String contact, Vehicle vehicle, Location initialLocation) Driver
        +goOnline(String driverId) void
        +goOffline(String driverId) void
        +requestRide(String riderId, Location pickup, Location dropoff, RideType rideType) Trip
        +acceptRide(String driverId, String tripId) void
        +startTrip(String tripId) void
        +endTrip(String tripId) void
    }

    TripObserver <|.. User
    User <|-- Rider
    User <|-- Driver
    Driver *-- Vehicle : has
    Driver --> Location : currentLocation
    Driver --> DriverStatus
    Vehicle --> RideType
    TripState <|.. RequestedState
    TripState <|.. AssignedState
    TripState <|.. InProgressState
    TripState <|.. CompletedState
    Trip o--> TripState : currentState
    Trip o--> TripObserver : observers
    Trip --> Rider
    Trip --> Driver
    Trip --> Location
    Trip --> TripStatus
    Trip *-- TripBuilder : nested
    TripBuilder ..> Trip : builds
    DriverMatchingStrategy <|.. NearestDriverMatchingStrategy
    PricingStrategy <|.. FlatRatePricingStrategy
    PricingStrategy <|.. VehicleBasedPricingStrategy
    RideSharingService o--> Rider
    RideSharingService o--> Driver
    RideSharingService o--> Trip
    RideSharingService --> PricingStrategy
    RideSharingService --> DriverMatchingStrategy
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Find the nearest driver | $O(D)$ | $O(1)$ | Scan D candidates and retain the closest eligible driver. |
| Read a trip | $O(1)$ | $O(1)$ | Expected lookup by trip ID. |
| Publish a transition | $O(L)$ | $O(1)$ | Visit L observers before counting their work. |

---

## Project Layout

```text
design-ride-hailing-service/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/ridehailing/
    │   ├── enums/
    │   │   ├── DriverStatus.java                     # ONLINE, IN_TRIP, OFFLINE
    │   │   ├── RideType.java                         # SEDAN, SUV, AUTO
    │   │   └── TripStatus.java                       # REQUESTED, ASSIGNED, IN_PROGRESS, COMPLETED …
    │   ├── models/
    │   │   ├── Driver.java                           # User · onUpdate()
    │   │   ├── Location.java                         # distanceTo()
    │   │   ├── Rider.java                            # User · onUpdate()
    │   │   ├── Trip.java                             # addObserver(), notifyObservers()
    │   │   ├── User.java                             # TripObserver · addTripToHistory()
    │   │   └── Vehicle.java                          # licenseNumber, model, type
    │   ├── observer/
    │   │   └── TripObserver.java                     # onUpdate()
    │   ├── states/
    │   │   ├── AssignedState.java                    # TripState · assign(), start()
    │   │   ├── CompletedState.java                   # TripState · assign(), start()
    │   │   ├── InProgressState.java                  # TripState · assign(), start()
    │   │   ├── RequestedState.java                   # TripState · assign(), start()
    │   │   └── TripState.java                        # assign(), start()
    │   ├── strategies/
    │   │   ├── matching/
    │   │   │   └── DriverMatchingStrategy.java       # DriverMatchingStrategy, NearestDriverMatchingStrategy
    │   │   └── pricing/
    │   │       ├── FlatRatePricingStrategy.java      # PricingStrategy · calculateFare()
    │   │       ├── PricingStrategy.java              # calculateFare()
    │   │       └── VehicleBasedPricingStrategy.java  # PricingStrategy · calculateFare()
    │   ├── RideSharingService.java                   # registerRider(), registerDriver()
    │   └── RideSharingServiceDemo.java               # Run the course scenarios
    └── test/java/com/systemdesign/lld/ridehailing/
        └── RideServiceTest.java                      # Pickup and destination distance
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `enums` | [DriverStatus.java](./src/main/java/com/systemdesign/lld/ridehailing/enums/DriverStatus.java) · [RideType.java](./src/main/java/com/systemdesign/lld/ridehailing/enums/RideType.java) · [TripStatus.java](./src/main/java/com/systemdesign/lld/ridehailing/enums/TripStatus.java) |
| `models` | [Driver.java](./src/main/java/com/systemdesign/lld/ridehailing/models/Driver.java) · [Location.java](./src/main/java/com/systemdesign/lld/ridehailing/models/Location.java) · [Rider.java](./src/main/java/com/systemdesign/lld/ridehailing/models/Rider.java) · [Trip.java](./src/main/java/com/systemdesign/lld/ridehailing/models/Trip.java) · [User.java](./src/main/java/com/systemdesign/lld/ridehailing/models/User.java) · [Vehicle.java](./src/main/java/com/systemdesign/lld/ridehailing/models/Vehicle.java) |
| `observer` | [TripObserver.java](./src/main/java/com/systemdesign/lld/ridehailing/observer/TripObserver.java) |
| `states` | [AssignedState.java](./src/main/java/com/systemdesign/lld/ridehailing/states/AssignedState.java) · [CompletedState.java](./src/main/java/com/systemdesign/lld/ridehailing/states/CompletedState.java) · [InProgressState.java](./src/main/java/com/systemdesign/lld/ridehailing/states/InProgressState.java) · [RequestedState.java](./src/main/java/com/systemdesign/lld/ridehailing/states/RequestedState.java) · [TripState.java](./src/main/java/com/systemdesign/lld/ridehailing/states/TripState.java) |
| `strategies/matching` | [DriverMatchingStrategy.java](./src/main/java/com/systemdesign/lld/ridehailing/strategies/matching/DriverMatchingStrategy.java) |
| `strategies/pricing` | [FlatRatePricingStrategy.java](./src/main/java/com/systemdesign/lld/ridehailing/strategies/pricing/FlatRatePricingStrategy.java) · [PricingStrategy.java](./src/main/java/com/systemdesign/lld/ridehailing/strategies/pricing/PricingStrategy.java) · [VehicleBasedPricingStrategy.java](./src/main/java/com/systemdesign/lld/ridehailing/strategies/pricing/VehicleBasedPricingStrategy.java) |
| Main | [RideSharingService.java](./src/main/java/com/systemdesign/lld/ridehailing/RideSharingService.java) · [RideSharingServiceDemo.java](./src/main/java/com/systemdesign/lld/ridehailing/RideSharingServiceDemo.java) |
| Local test | [RideServiceTest.java](./src/test/java/com/systemdesign/lld/ridehailing/RideServiceTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-uber#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-uber#5-run-and-test)

In Java, the builder is nested as `Trip.TripBuilder`.

From this folder, run the local check for **pickup and destination distance** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.ridehailing.RideServiceTest
java -cp "$classes" com.systemdesign.lld.ridehailing.RideSharingServiceDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Pickup and destination distance

Driver Bob is now ONLINE
Driver Charlie is now ONLINE
Driver David is now ONLINE

--- New Ride Request from Alice ---
Finding nearest drivers for ride type: SEDAN
Found 1 available driver(s).
Estimated fare: $13.11
Notifying nearby drivers of the new ride request...
 > Notifying Bob at Location(1.0, 1.0)
--- Notification for Driver Bob ---
  Trip 7da077cd-0b09-4b65-9658-856f8611957c status: REQUESTED.
  A new ride is available for you to accept.
--------------------------------


--- Driver Bob accepted the ride ---
--- Notification for Rider Alice ---
  Trip 7da077cd-0b09-4b65-9658-856f8611957c is now ASSIGNED.
  Driver: Bob in a Toyota Prius (KA01-1234)
--------------------------------

--- Notification for Driver Bob ---
  Trip 7da077cd-0b09-4b65-9658-856f8611957c status: ASSIGNED.
--------------------------------

Driver Bob is now IN_TRIP

--- Trip 7da077cd-0b09-4b65-9658-856f8611957c is starting ---
--- Notification for Rider Alice ---
  Trip 7da077cd-0b09-4b65-9658-856f8611957c is now IN_PROGRESS.
  Driver: Bob in a Toyota Prius (KA01-1234)
--------------------------------

--- Notification for Driver Bob ---
  Trip 7da077cd-0b09-4b65-9658-856f8611957c status: IN_PROGRESS.
--------------------------------


--- Trip 7da077cd-0b09-4b65-9658-856f8611957c is ending ---
--- Notification for Rider Alice ---
  Trip 7da077cd-0b09-4b65-9658-856f8611957c is now COMPLETED.
  Driver: Bob in a Toyota Prius (KA01-1234)
--------------------------------

--- Notification for Driver Bob ---
  Trip 7da077cd-0b09-4b65-9658-856f8611957c status: COMPLETED.
--------------------------------

Driver Bob is now ONLINE
Driver Bob is now back online at Location(5.0, 5.0)

--- Checking Trip History ---
Alice's trip history: [Trip [id=7da077cd-0b09-4b65-9658-856f8611957c, status=COMPLETED, fare=$13.11]]
Bob's trip history: [Trip [id=7da077cd-0b09-4b65-9658-856f8611957c, status=COMPLETED, fare=$13.11]]

=============================================

--- New Ride Request from Harry ---
Finding nearest drivers for ride type: SUV
Found 1 available driver(s).
Estimated fare: $18.06
Notifying nearby drivers of the new ride request...
 > Notifying Charlie at Location(2.0, 2.0)
--- Notification for Driver Charlie ---
  Trip dd22c378-ea58-4baf-b414-f9eff4cf57e5 status: REQUESTED.
  A new ride is available for you to accept.
--------------------------------


--- Driver Charlie accepted the ride ---
--- Notification for Rider Harry ---
  Trip dd22c378-ea58-4baf-b414-f9eff4cf57e5 is now ASSIGNED.
  Driver: Charlie in a Honda CRV (KA02-5678)
--------------------------------

--- Notification for Driver Charlie ---
  Trip dd22c378-ea58-4baf-b414-f9eff4cf57e5 status: ASSIGNED.
--------------------------------

Driver Charlie is now IN_TRIP

--- Trip dd22c378-ea58-4baf-b414-f9eff4cf57e5 is starting ---
--- Notification for Rider Harry ---
  Trip dd22c378-ea58-4baf-b414-f9eff4cf57e5 is now IN_PROGRESS.
  Driver: Charlie in a Honda CRV (KA02-5678)
--------------------------------

--- Notification for Driver Charlie ---
  Trip dd22c378-ea58-4baf-b414-f9eff4cf57e5 status: IN_PROGRESS.
--------------------------------


--- Trip dd22c378-ea58-4baf-b414-f9eff4cf57e5 is ending ---
--- Notification for Rider Harry ---
  Trip dd22c378-ea58-4baf-b414-f9eff4cf57e5 is now COMPLETED.
  Driver: Charlie in a Honda CRV (KA02-5678)
--------------------------------

--- Notification for Driver Charlie ---
  Trip dd22c378-ea58-4baf-b414-f9eff4cf57e5 status: COMPLETED.
--------------------------------

Driver Charlie is now ONLINE
Driver Charlie is now back online at Location(8.0, 8.0)
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-uber#6-concurrency-and-thread-safety)

Singleton creation is synchronized. Driver selection and acceptance are separate decisions. Two trips must never both transition to active with the same driver.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
class Driver extends User {

    public synchronized boolean tryClaimForTrip() {
        if (status != DriverStatus.ONLINE) {
            return false;
        }
        setStatus(DriverStatus.IN_TRIP);
        return true;
    }
}

public void acceptRide(String driverId, String tripId) {
    Driver driver = drivers.get(driverId);
    Trip trip = trips.get(tripId);
    if (driver == null || trip == null)
        throw new NoSuchElementException("Driver or Trip not found");

    if (!driver.tryClaimForTrip()) {
        System.out.println("Driver no longer available, finding another...");
        return;
    }
    trip.assignDriver(driver);
}
```

```java
class Trip {

    public synchronized void startTrip() {
        currentState.start(this);
        notifyObservers();
    }

    public synchronized void endTrip() {
        currentState.end(this);
        notifyObservers();
    }

    public synchronized void assignDriver(Driver driver) {
        currentState.assign(this, driver);
        addObserver(driver);
        notifyObservers();
    }
}
```

```java
class Trip {

    private final List<TripObserver> observers = new CopyOnWriteArrayList<>();

    private void notifyObservers() {

        observers.forEach(o -> o.onUpdate(this));
    }
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-uber#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Surge Pricing</summary>

```java
class SurgePricingStrategy implements PricingStrategy {
    private final PricingStrategy base;
    private final DemandMonitor demandMonitor;

    public SurgePricingStrategy(PricingStrategy base, DemandMonitor demandMonitor) {
        this.base = base;
        this.demandMonitor = demandMonitor;
    }

    @Override
    public double calculateFare(Location pickup, Location dropoff, RideType rideType) {
        double fare = base.calculateFare(pickup, dropoff, rideType);
        double multiplier = demandMonitor.getSurgeMultiplier(pickup);
        return fare * multiplier;
    }
}
```

</details>

<details>
<summary>Ride Pooling</summary>

```java
class PooledTrip {
    private final List<Rider> riders = new ArrayList<>();
    private final List<Location> stops = new ArrayList<>();
    private double totalFare;

    public void addRider(Rider rider, Location pickup, Location dropoff, double share) {
        riders.add(rider);
        stops.add(pickup);
        stops.add(dropoff);
        totalFare += share;
    }

    public double getFarePerRider() {
        return riders.isEmpty() ? 0 : totalFare / riders.size();
    }
}
```

</details>

<details>
<summary>Ratings and Feedback</summary>

```java
class Rating {
    private final String tripId;
    private final int stars;
    private final String comment;

    public Rating(String tripId, int stars, String comment) {
        if (stars < 1 || stars > 5) {
            throw new IllegalArgumentException("Stars must be between 1 and 5");
        }
        this.tripId = tripId;
        this.stars = stars;
        this.comment = comment;
    }

    public int getStars() { return stars; }
}

class User {
    private double ratingSum = 0;
    private int ratingCount = 0;

    public void addRating(Rating rating) {
        ratingSum += rating.getStars();
        ratingCount++;
    }

    public double getAverageRating() {
        return ratingCount == 0 ? 0 : ratingSum / ratingCount;
    }
}
```

</details>
