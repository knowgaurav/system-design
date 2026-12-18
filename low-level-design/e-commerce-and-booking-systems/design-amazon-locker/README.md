# Design Amazon Locker

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Locker assignment`, `One-time pickup`, `Expiry`

`LockerSystem` finds a `LockerLocation` and uses `LockerAssignmentStrategy` to choose a suitable compartment. `LockerCode` authorizes pickup. `NotificationService` communicates the assignment.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.2 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-amazon-locker#3-2-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  A small package arrives when small and large compartments are free. The smallest-fit policy leaves the large compartment available for a parcel that cannot fit elsewhere.

**Trace the demo** · [AmazonLockerDemo](./src/main/java/com/systemdesign/lld/amazonlocker/AmazonLockerDemo.java)

An incorrect pickup code leaves the package available for the correct code. The successful attempt changes its state to `PICKED_UP`.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **How do you handle two simultaneous deliveries?** | Choose and claim the locker in one operation, then update the package mapping and generate the pickup credential. |
| **Why does an expired code not free a compartment?** | The parcel may still be inside. Disable customer pickup, then release the compartment only after physical removal. |
| **When can a pickup code be reused?** | A successful pickup consumes it. Check the code, expiry and package state together so two requests cannot both collect the parcel. |
| **What must a return refund verify?** | Link the return to a collected parcel, verify that the return was accepted and record the refund once. A repeated approval should never credit the customer twice. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class LockerSize {
        <<enumeration>>
        SMALL
        MEDIUM
        LARGE
        XL
        -double maxHeight
        -double maxWidth
        -double maxDepth
    }

    class LockerStatus {
        <<enumeration>>
        AVAILABLE
        OCCUPIED
        OUT_OF_SERVICE
    }

    class PackageStatus {
        <<enumeration>>
        CREATED
        DELIVERED
        PICKED_UP
        RETURNED
    }

    class Package {
        -String id
        -String orderId
        -LockerSize lockerSize
        -PackageStatus status
    }

    class LockerCode {
        -String code
        -String packageId
        -datetime expirationTime
        +isExpired() boolean
    }

    class LockerAssignmentStrategy {
        <<interface>>
        +assignLocker(LockerSize lockerSize, List~Locker~ availableLockers) Locker
    }

    class NotificationService {
        <<interface>>
        +notifyCustomer(String orderId, String code, String lockerAddress, datetime expirationTime)
    }

    class SmallestLockerStrategy {
        +assignLocker(LockerSize lockerSize, List~Locker~ availableLockers) Locker
    }

    class ConsoleNotificationService {
        +notifyCustomer(String orderId, String code, String lockerAddress, datetime expirationTime)
    }

    class Locker {
        -String id
        -LockerSize size
        -LockerStatus status
        -Package currentPackage
        -LockerCode currentCode
        +assignPackage(Package pkg, LockerCode code)
        +releasePackage() Package
    }

    class LockerLocation {
        -String id
        -String address
        -Map~String, Locker~ lockers
        +addLocker(Locker locker)
        +getAvailableLockersBySize(LockerSize size) List~Locker~
    }

    class LockerSystem {
        -LockerSystem instance
        -Map~String, LockerLocation~ locations
        -Map~String, String~ packageLockerMap
        +deliverPackage(Package pkg, String locationId)
        +pickupPackage(String locationId, String lockerId, String code) Package
        +cleanupExpiredPackages()
    }

    Package --> LockerSize : requires
    Package --> PackageStatus : tracks
    LockerCode --> Package : references
    Locker --> LockerSize : has
    Locker --> LockerStatus : tracks
    Locker o-- Package : holds
    Locker o-- LockerCode : holds
    LockerLocation *-- Locker : contains
    LockerAssignmentStrategy <|.. SmallestLockerStrategy
    NotificationService <|.. ConsoleNotificationService
    LockerSystem *-- LockerLocation : manages
    LockerSystem --> LockerAssignmentStrategy : uses
    LockerSystem --> NotificationService : uses
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Find a fitting locker | $O(L)$ | $O(1)$ | Single pass over L lockers with a best-so-far candidate. |
| Find a parcel assignment | $O(1)$ | $O(1)$ | Expected package ID lookup. |

---

## Project Layout

```text
design-amazon-locker/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/amazonlocker/
    │   ├── enums/
    │   │   ├── LockerSize.java                       # SMALL, MEDIUM, LARGE, XL
    │   │   ├── LockerStatus.java                     # AVAILABLE, OCCUPIED, OUT_OF_SERVICE
    │   │   └── PackageStatus.java                    # CREATED, DELIVERED, PICKED_UP, RETURNED
    │   ├── exceptions/
    │   │   ├── InvalidCodeException.java             # Pickup code mismatch
    │   │   ├── NoAvailableLockerException.java       # No eligible locker remains
    │   │   ├── PackageAlreadyPickedUpException.java  # Repeated collection attempt
    │   │   └── PackageExpiredException.java          # Pickup window has closed
    │   ├── models/
    │   │   ├── Locker.java                           # assignPackage(), releasePackage()
    │   │   ├── LockerCode.java                       # code, packageId, expirationTime
    │   │   ├── LockerLocation.java                   # addLocker()
    │   │   ├── LockerSystem.java                     # addLocation(), deliverPackage()
    │   │   └── Package.java                          # id, orderId, lockerSize, status
    │   ├── services/
    │   │   ├── ConsoleNotificationService.java       # NotificationService · notifyCustomer()
    │   │   └── NotificationService.java              # notifyCustomer()
    │   ├── strategies/
    │   │   ├── LockerAssignmentStrategy.java         # assignLocker()
    │   │   └── SmallestLockerStrategy.java           # LockerAssignmentStrategy · assignLocker()
    │   └── AmazonLockerDemo.java                     # Run the course scenarios
    └── test/java/com/systemdesign/lld/amazonlocker/
        └── LockerHubTest.java                        # Locker assignment and release
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `enums` | [LockerSize.java](./src/main/java/com/systemdesign/lld/amazonlocker/enums/LockerSize.java) · [LockerStatus.java](./src/main/java/com/systemdesign/lld/amazonlocker/enums/LockerStatus.java) · [PackageStatus.java](./src/main/java/com/systemdesign/lld/amazonlocker/enums/PackageStatus.java) |
| `exceptions` | [InvalidCodeException.java](./src/main/java/com/systemdesign/lld/amazonlocker/exceptions/InvalidCodeException.java) · [NoAvailableLockerException.java](./src/main/java/com/systemdesign/lld/amazonlocker/exceptions/NoAvailableLockerException.java) · [PackageAlreadyPickedUpException.java](./src/main/java/com/systemdesign/lld/amazonlocker/exceptions/PackageAlreadyPickedUpException.java) · [PackageExpiredException.java](./src/main/java/com/systemdesign/lld/amazonlocker/exceptions/PackageExpiredException.java) |
| `models` | [Locker.java](./src/main/java/com/systemdesign/lld/amazonlocker/models/Locker.java) · [LockerCode.java](./src/main/java/com/systemdesign/lld/amazonlocker/models/LockerCode.java) · [LockerLocation.java](./src/main/java/com/systemdesign/lld/amazonlocker/models/LockerLocation.java) · [LockerSystem.java](./src/main/java/com/systemdesign/lld/amazonlocker/models/LockerSystem.java) · [Package.java](./src/main/java/com/systemdesign/lld/amazonlocker/models/Package.java) |
| `services` | [ConsoleNotificationService.java](./src/main/java/com/systemdesign/lld/amazonlocker/services/ConsoleNotificationService.java) · [NotificationService.java](./src/main/java/com/systemdesign/lld/amazonlocker/services/NotificationService.java) |
| `strategies` | [LockerAssignmentStrategy.java](./src/main/java/com/systemdesign/lld/amazonlocker/strategies/LockerAssignmentStrategy.java) · [SmallestLockerStrategy.java](./src/main/java/com/systemdesign/lld/amazonlocker/strategies/SmallestLockerStrategy.java) |
| Main | [AmazonLockerDemo.java](./src/main/java/com/systemdesign/lld/amazonlocker/AmazonLockerDemo.java) |
| Local test | [LockerHubTest.java](./src/test/java/com/systemdesign/lld/amazonlocker/LockerHubTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-amazon-locker#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-amazon-locker#5-run-and-test)

The expiry comparison is strict. If cleanup and delivery read the same clock value, the immediate-expiry example can still show `DELIVERED`.

From this folder, run the local check for **locker assignment and release** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.amazonlocker.LockerHubTest
java -cp "$classes" com.systemdesign.lld.amazonlocker.AmazonLockerDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Locker assignment and release

========== SCENARIO 1: Successful Delivery & Pickup ==========
[NOTIFICATION] Order ORD-001: Your package is ready for pickup!
  Locker Location: 123 Main St, Seattle
  Pickup Code: 351486
  Expires: 2026-12-31 13:04:43
Package PKG-001 delivered. Status: DELIVERED
Package picked up. Status: PICKED_UP

========== SCENARIO 2: Wrong Code Then Correct Code ==========
[NOTIFICATION] Order ORD-002: Your package is ready for pickup!
  Locker Location: 123 Main St, Seattle
  Pickup Code: 918259
  Expires: 2026-12-31 13:04:43
Package PKG-002 delivered. Status: DELIVERED
Wrong code attempt: Invalid pickup code for locker L3
Correct code used. Package picked up. Status: PICKED_UP

========== SCENARIO 3: Expired Package Cleanup ==========
[NOTIFICATION] Order ORD-003: Your package is ready for pickup!
  Locker Location: 123 Main St, Seattle
  Pickup Code: 298172
  Expires: 2026-12-28 13:04:43
Package PKG-003 delivered with immediate expiry.
Running cleanup...
Package PKG-003 status after cleanup: DELIVERED
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-amazon-locker#6-concurrency-and-thread-safety)

A locker serializes assignment and release. Selection can still race with another delivery. Pickup and expiry must agree on which operation consumes the package.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
public synchronized void assignPackage(Package pkg, LockerCode code) {
    if (status != LockerStatus.AVAILABLE) {
        throw new IllegalStateException("Locker " + id + " is not available");
    }
    this.currentPackage = pkg;
    this.currentCode = code;
    this.status = LockerStatus.OCCUPIED;
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-amazon-locker#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Adding a New Locker Size</summary>

```java
enum LockerSize {
    XS(10, 15, 20),
    SMALL(20, 25, 30),
    MEDIUM(30, 35, 40),
    LARGE(40, 45, 55),
    XL(55, 60, 70);

}
```

</details>

<details>
<summary>Different Assignment Strategy</summary>

```java
class RoundRobinStrategy implements LockerAssignmentStrategy {
    private int lastAssignedIndex = 0;

    @Override
    public synchronized Locker assignLocker(LockerSize requiredSize, List<Locker> availableLockers) {
        LockerSize[] sizes = LockerSize.values();

        for (int i = requiredSize.ordinal(); i < sizes.length; i++) {
            LockerSize targetSize = sizes[i];
            List<Locker> matching = new ArrayList<>();
            for (Locker locker : availableLockers) {
                if (locker.getSize() == targetSize && locker.isAvailable()) {
                    matching.add(locker);
                }
            }
            if (!matching.isEmpty()) {
                lastAssignedIndex = (lastAssignedIndex + 1) % matching.size();
                return matching.get(lastAssignedIndex);
            }
        }

        throw new NoAvailableLockerException(
            "No available locker for size " + requiredSize + " or larger"
        );
    }
}
```

```java
system.setAssignmentStrategy(new RoundRobinStrategy());
```

</details>

<details>
<summary>SMS or Email Notifications</summary>

```java
class SmsNotificationService implements NotificationService {
    private final SmsClient smsClient;
    private final Map<String, String> orderPhoneMap;

    public SmsNotificationService(SmsClient smsClient, Map<String, String> orderPhoneMap) {
        this.smsClient = smsClient;
        this.orderPhoneMap = orderPhoneMap;
    }

    @Override
    public void notifyCustomer(String orderId, String code, String lockerAddress, long expirationTime) {
        String phone = orderPhoneMap.get(orderId);
        String message = "Your package for order " + orderId + " is ready! "
            + "Pickup code: " + code + " at " + lockerAddress;
        smsClient.send(phone, message);
    }
}
```

</details>

<details>
<summary>Locker Return with Refund</summary>

```java
enum PackageStatus {
    CREATED, DELIVERED, PICKED_UP, RETURNED, RETURN_REQUESTED
}
```

```java
public void requestReturn(Package pkg, String locationId) {
    LockerLocation location = locations.get(locationId);
    List<Locker> availableLockers = location.getAllLockers();
    Locker locker = assignmentStrategy.assignLocker(pkg.getLockerSize(), availableLockers);

    String code = generateCode();
    long expirationTime = System.currentTimeMillis() + (7L * 24 * 60 * 60 * 1000);
    LockerCode lockerCode = new LockerCode(code, pkg.getId(), expirationTime);

    locker.assignPackage(pkg, lockerCode);
    pkg.setStatus(PackageStatus.RETURN_REQUESTED);
    packageLockerMap.put(pkg.getId(), locker.getId());
    packageLocationMap.put(pkg.getId(), locationId);
}
```

</details>
