# Design Elevator System

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Nearest car, ordered stops

Route a hall call to the closest car. Each car services its ordered stops in the current direction before reversing.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class ElevatorDemo {
        +main()
    }
    class ElevatorController {
        +route()
        +maintenance()
        +call()
        +floor()
    }
    class Elevator {
        +floor()
        +direction()
        +request()
        +tick()
    }
    class Display {
        +show()
        +at()
    }
    class DispatchStrategy
    class Request
    class ElevatorSystem {
        +call()
        +tick()
    }
    class Floor
    ElevatorDemo ..> ElevatorController
    ElevatorDemo ..> Display
    ElevatorDemo ..> DispatchStrategy
    ElevatorDemo ..> Request
    ElevatorDemo ..> Floor
    ElevatorController ..> Elevator
    ElevatorController ..> DispatchStrategy
    ElevatorController ..> Request
    Request ..> Floor
    ElevatorSystem ..> Elevator
```

### Rules and scope

Cars start on floor zero. A tick moves one floor or opens the doors. Equal requests coalesce while pending. A controller tick advances the fleet under a shared lock.

## Complexity and Trade-offs

Dispatch scans C cars in O(C) time. Each car manages S stops in O(log S) per insertion. Distance alone can favor a car moving away from the caller.

## Extensions

Zoned and express routes, VIP dispatch, maintenance and idle parking.

Scanning the fleet costs O(C). VIP calls temporarily override ordinary stops. A car with riders must finish its route before maintenance.

## Concurrency and Thread Safety

Fleet owns car selection, reservations and ticks under one monitor. A pending pickup maps to exactly one car until serviced.

## Test Coverage

- **Behavior**  [`reverseAfterLastStop`](./src/test/java/com/systemdesign/lld/elevator/ElevatorSystemTest.java), [`nearestCar`](./src/test/java/com/systemdesign/lld/elevator/ElevatorSystemTest.java), [`requestCurrentFloor`](./src/test/java/com/systemdesign/lld/elevator/ElevatorSystemTest.java), [`zoning`](./src/test/java/com/systemdesign/lld/elevator/ElevatorSystemTest.java), [`priorityAndParking`](./src/test/java/com/systemdesign/lld/elevator/ElevatorSystemTest.java), [`zoneAndDoorSafety`](./src/test/java/com/systemdesign/lld/elevator/ElevatorSystemTest.java)
- **Concurrency**  [`oneAssignment`](./src/main/java/com/systemdesign/lld/elevator/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`ElevatorController.java`](./src/main/java/com/systemdesign/lld/elevator/ElevatorController.java)
- [`ElevatorDemo.java`](./src/main/java/com/systemdesign/lld/elevator/ElevatorDemo.java)
- [`ElevatorSystem.java`](./src/main/java/com/systemdesign/lld/elevator/ElevatorSystem.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/elevator/concurrency/ConcurrencyDemo.java)

**enums**

- [`Direction.java`](./src/main/java/com/systemdesign/lld/elevator/enums/Direction.java)
- [`DoorState.java`](./src/main/java/com/systemdesign/lld/elevator/enums/DoorState.java)
- [`ElevatorState.java`](./src/main/java/com/systemdesign/lld/elevator/enums/ElevatorState.java)
- [`RequestType.java`](./src/main/java/com/systemdesign/lld/elevator/enums/RequestType.java)

**exceptions**

- [`ElevatorException.java`](./src/main/java/com/systemdesign/lld/elevator/exceptions/ElevatorException.java)

**models**

- [`Door.java`](./src/main/java/com/systemdesign/lld/elevator/models/Door.java)
- [`Elevator.java`](./src/main/java/com/systemdesign/lld/elevator/models/Elevator.java)
- [`Floor.java`](./src/main/java/com/systemdesign/lld/elevator/models/Floor.java)
- [`Request.java`](./src/main/java/com/systemdesign/lld/elevator/models/Request.java)

**observers**

- [`Display.java`](./src/main/java/com/systemdesign/lld/elevator/observers/Display.java)
- [`ElevatorObserver.java`](./src/main/java/com/systemdesign/lld/elevator/observers/ElevatorObserver.java)

**strategies**

- [`DispatchStrategy.java`](./src/main/java/com/systemdesign/lld/elevator/strategies/DispatchStrategy.java)
- [`NearestElevatorStrategy.java`](./src/main/java/com/systemdesign/lld/elevator/strategies/NearestElevatorStrategy.java)
- [`ZoneBasedStrategy.java`](./src/main/java/com/systemdesign/lld/elevator/strategies/ZoneBasedStrategy.java)

**tests**

- [`ElevatorSystemTest.java`](./src/test/java/com/systemdesign/lld/elevator/ElevatorSystemTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.elevator.ElevatorSystemTest
java -cp out com.systemdesign.lld.elevator.ElevatorDemo
java -cp out com.systemdesign.lld.elevator.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] reverseAfterLastStop
  [PASS] nearestCar
  [PASS] requestCurrentFloor
  [PASS] zoning
  [PASS] priorityAndParking
  [PASS] oneAssignment
  [PASS] zoneAndDoorSafety
Results: 7 passed, 0 failed
Local car = 1
Express car = 0
1
Verified oneAssignment
```
