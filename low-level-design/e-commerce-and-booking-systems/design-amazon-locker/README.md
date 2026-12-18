# Design Amazon Locker

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Best fit, expiring pickup codes

Store a parcel in the smallest available locker and issue a single-use pickup code.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class AmazonLockerDemo {
        +main()
    }
    class LockerSystem {
        +store()
        +collect()
        +removeExpired()
        +deliver()
    }
    class LockerSize
    class SmallestLockerStrategy {
        +order()
    }
    class ConsoleNotificationService {
        +send()
    }
    class LockerLocation {
        +open()
    }
    class Locker
    class Package
    AmazonLockerDemo ..> LockerSystem
    AmazonLockerDemo ..> LockerSize
    AmazonLockerDemo ..> SmallestLockerStrategy
    AmazonLockerDemo ..> ConsoleNotificationService
    LockerSystem ..> LockerSize
    LockerSystem ..> SmallestLockerStrategy
    SmallestLockerStrategy ..> LockerSize
    LockerLocation ..> LockerSystem
    LockerLocation ..> Locker
    Locker ..> LockerSize
    Package ..> LockerSize
```

### Rules and scope

At the deadline, customer collection stops. The physical compartment stays occupied until staff remove the parcel. The caller supplies the current time.

## Complexity and Trade-offs

Scanning L lockers costs O(L). Keeping expired parcels in the occupancy map avoids assigning a compartment that still contains a package.

## Extensions

Extra-large lockers, selectable placement, delivery alerts and returns with refunds.

The default policy chooses the smallest fit. A return occupies a locker until staff collect it. Outbound messages are delivered by an injected adapter.

## Concurrency and Thread Safety

Assignment, expiry and pickup share the location monitor. A return can only start for a collected parcel. Refund approval consumes the return record once.

## Test Coverage

- **Behavior**  [`oneTimeCode`](./src/test/java/com/systemdesign/lld/amazonlocker/LockerHubTest.java), [`expiration`](./src/test/java/com/systemdesign/lld/amazonlocker/LockerHubTest.java), [`reuseAfterCollection`](./src/test/java/com/systemdesign/lld/amazonlocker/LockerHubTest.java), [`placement`](./src/test/java/com/systemdesign/lld/amazonlocker/LockerHubTest.java), [`refundOnce`](./src/test/java/com/systemdesign/lld/amazonlocker/LockerHubTest.java), [`branchPickup`](./src/test/java/com/systemdesign/lld/amazonlocker/LockerHubTest.java)
- **Concurrency**  [`allocationRace`](./src/main/java/com/systemdesign/lld/amazonlocker/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`AmazonLockerDemo.java`](./src/main/java/com/systemdesign/lld/amazonlocker/AmazonLockerDemo.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/amazonlocker/concurrency/ConcurrencyDemo.java)

**enums**

- [`LockerSize.java`](./src/main/java/com/systemdesign/lld/amazonlocker/enums/LockerSize.java)
- [`LockerStatus.java`](./src/main/java/com/systemdesign/lld/amazonlocker/enums/LockerStatus.java)
- [`PackageStatus.java`](./src/main/java/com/systemdesign/lld/amazonlocker/enums/PackageStatus.java)

**exceptions**

- [`InvalidCodeException.java`](./src/main/java/com/systemdesign/lld/amazonlocker/exceptions/InvalidCodeException.java)
- [`NoAvailableLockerException.java`](./src/main/java/com/systemdesign/lld/amazonlocker/exceptions/NoAvailableLockerException.java)
- [`PackageAlreadyPickedUpException.java`](./src/main/java/com/systemdesign/lld/amazonlocker/exceptions/PackageAlreadyPickedUpException.java)
- [`PackageExpiredException.java`](./src/main/java/com/systemdesign/lld/amazonlocker/exceptions/PackageExpiredException.java)

**models**

- [`Locker.java`](./src/main/java/com/systemdesign/lld/amazonlocker/models/Locker.java)
- [`LockerCode.java`](./src/main/java/com/systemdesign/lld/amazonlocker/models/LockerCode.java)
- [`LockerLocation.java`](./src/main/java/com/systemdesign/lld/amazonlocker/models/LockerLocation.java)
- [`LockerSystem.java`](./src/main/java/com/systemdesign/lld/amazonlocker/models/LockerSystem.java)
- [`Package.java`](./src/main/java/com/systemdesign/lld/amazonlocker/models/Package.java)

**services**

- [`ConsoleNotificationService.java`](./src/main/java/com/systemdesign/lld/amazonlocker/services/ConsoleNotificationService.java)
- [`NotificationService.java`](./src/main/java/com/systemdesign/lld/amazonlocker/services/NotificationService.java)

**strategies**

- [`LockerAssignmentStrategy.java`](./src/main/java/com/systemdesign/lld/amazonlocker/strategies/LockerAssignmentStrategy.java)
- [`SmallestLockerStrategy.java`](./src/main/java/com/systemdesign/lld/amazonlocker/strategies/SmallestLockerStrategy.java)

**tests**

- [`LockerHubTest.java`](./src/test/java/com/systemdesign/lld/amazonlocker/LockerHubTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.amazonlocker.LockerHubTest
java -cp out com.systemdesign.lld.amazonlocker.AmazonLockerDemo
java -cp out com.systemdesign.lld.amazonlocker.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] oneTimeCode
  [PASS] expiration
  [PASS] reuseAfterCollection
  [PASS] placement
  [PASS] refundOnce
  [PASS] allocationRace
  [PASS] branchPickup
Results: 7 passed, 0 failed
Box ready in L
Refund = 250
Verified allocationRace
```
