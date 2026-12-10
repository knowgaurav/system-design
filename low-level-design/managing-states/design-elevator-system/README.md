# Design Elevator System

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Dispatch Strategy`, `Sorted sets`, `Observer`

`ElevatorController` chooses a car for a request. `Elevator` maintains ordered stops for each direction, and `Display` receives updates through `ElevatorObserver`.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-elevator-system#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  A car moves up from floor 3 with stops at 5 and 8. A new upward stop at 6 fits between them. A downward request needs a separate dispatch decision.

**Trace the demo** · [ElevatorDemo](./src/main/java/com/systemdesign/lld/elevator/ElevatorDemo.java)

Start with ten floors and three cars. A hall request includes direction and needs dispatch. A car button already identifies the elevator that should receive the stop.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why separate dispatch from stop order?** | `DispatchStrategy` chooses among cars. The chosen car then orders its own stops. `ZoneBasedStrategy` can change assignment without changing how a car visits floors. |
| **Why use two sorted sets?** | Upward and downward stops need opposite traversal orders. A set also collapses duplicate stops in the same direction. |
| **What happens if a request arrives during movement?** | Protect insertion and selection of the next stop with the same lock. Release that lock before a lengthy movement or display callback. |
| **Can an idle car always park itself?** | Check priority requests, maintenance and its service zone first. A parking destination should yield to a real pickup. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class Direction {
        <<enumeration>>
        UP
        DOWN
        IDLE
    }

    class ElevatorState {
        <<enumeration>>
        IDLE
        MOVING_UP
        MOVING_DOWN
        DOOR_OPEN
        OUT_OF_SERVICE
    }

    class DoorState {
        <<enumeration>>
        OPEN
        CLOSED
    }

    class RequestType {
        <<enumeration>>
        INTERNAL
        EXTERNAL
    }

    class ElevatorException {
        +ElevatorException(String message)
    }

    class Request {
        -int floor
        -Direction direction
        -RequestType type
        -long timestamp
    }

    class Door {
        -DoorState state
        +open()
        +close()
        +isOpen() boolean
    }

    class ElevatorObserver {
        <<interface>>
        +onElevatorStateChanged(int elevatorId, int floor, Direction direction)
    }

    class DispatchStrategy {
        <<interface>>
        +selectElevator(List~Elevator~ elevators, int floor, Direction direction) Elevator
    }

    class Display {
        -int elevatorId
        -int currentFloor
        -Direction currentDirection
        +onElevatorStateChanged(int elevatorId, int floor, Direction direction)
        +show()
    }

    class Elevator {
        -int id
        -int currentFloor
        -Direction direction
        -ElevatorState state
        -sortedSet~int~ upRequests
        -sortedSet~int~ downRequests
        +addRequest(int floor, Direction direction)
        +moveToFloor(int floor)
        +notifyObservers()
    }

    class Floor {
        -int floorNumber
        -boolean upButtonPressed
        -boolean downButtonPressed
    }

    class NearestElevatorStrategy {
        -int totalFloors
        +selectElevator(List~Elevator~ elevators, int floor, Direction direction) Elevator
    }

    class ZoneBasedStrategy {
        -Map~int, int~ zoneAssignments
        +selectElevator(List~Elevator~ elevators, int floor, Direction direction) Elevator
    }

    class ElevatorController {
        -boolean running
        +run()
        +stop()
    }

    class ElevatorSystem {
        -ElevatorSystem instance
        -DispatchStrategy dispatchStrategy
        +requestElevator(int floor, Direction direction)
        +setDispatchStrategy(DispatchStrategy strategy)
        +shutdown()
    }

    Request --> Direction : has
    Request --> RequestType : has
    Door --> DoorState : has
    Elevator --> Direction : tracks
    Elevator --> ElevatorState : tracks
    Elevator *-- Door : owns
    Elevator *-- Display : owns cabin display
    Elevator --> ElevatorObserver : notifies
    Floor *-- Display : owns floor display
    ElevatorObserver <|.. Display
    DispatchStrategy <|.. NearestElevatorStrategy
    DispatchStrategy <|.. ZoneBasedStrategy
    ElevatorController --> Elevator : controls
    ElevatorSystem *-- ElevatorController : owns
    ElevatorSystem --> DispatchStrategy : uses
    ElevatorSystem --> Elevator : manages
    ElevatorSystem --> Floor : manages
    Elevator ..> ElevatorException : throws
    ElevatorSystem ..> ElevatorException : throws
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Assign by distance | $O(C)$ | $O(1)$ | Scan C eligible cars. |
| Insert a stop | $O(\log S)$ | $O(1)$ | Balanced tree with S pending stops and one new node. |

---

## Project Layout

```text
design-elevator-system/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/elevator/
    │   ├── enums/
    │   │   ├── Direction.java                # UP, DOWN, IDLE
    │   │   ├── DoorState.java                # OPEN, CLOSED
    │   │   ├── ElevatorState.java            # IDLE, MOVING_UP, MOVING_DOWN, DOOR_OPEN …
    │   │   └── RequestType.java              # INTERNAL, EXTERNAL
    │   ├── exceptions/
    │   │   └── ElevatorException.java        # Invalid elevator operation
    │   ├── models/
    │   │   ├── Door.java                     # open(), close()
    │   │   ├── Elevator.java                 # addRequest(), moveToFloor()
    │   │   ├── Floor.java                    # pressUpButton(), pressDownButton()
    │   │   └── Request.java                  # floor, direction, type, timestamp
    │   ├── observers/
    │   │   ├── Display.java                  # onElevatorStateChanged(), show()
    │   │   └── ElevatorObserver.java         # onElevatorStateChanged()
    │   ├── strategies/
    │   │   ├── DispatchStrategy.java         # selectElevator()
    │   │   ├── NearestElevatorStrategy.java  # DispatchStrategy · selectElevator()
    │   │   └── ZoneBasedStrategy.java        # DispatchStrategy · selectElevator()
    │   ├── ElevatorController.java           # Runnable · run(), stop()
    │   ├── ElevatorDemo.java                 # Run the course scenarios
    │   └── ElevatorSystem.java               # requestElevator(), shutdown()
    └── test/java/com/systemdesign/lld/elevator/
        └── ElevatorSystemTest.java           # Door state transitions
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `enums` | [Direction.java](./src/main/java/com/systemdesign/lld/elevator/enums/Direction.java) · [DoorState.java](./src/main/java/com/systemdesign/lld/elevator/enums/DoorState.java) · [ElevatorState.java](./src/main/java/com/systemdesign/lld/elevator/enums/ElevatorState.java) · [RequestType.java](./src/main/java/com/systemdesign/lld/elevator/enums/RequestType.java) |
| `exceptions` | [ElevatorException.java](./src/main/java/com/systemdesign/lld/elevator/exceptions/ElevatorException.java) |
| `models` | [Door.java](./src/main/java/com/systemdesign/lld/elevator/models/Door.java) · [Elevator.java](./src/main/java/com/systemdesign/lld/elevator/models/Elevator.java) · [Floor.java](./src/main/java/com/systemdesign/lld/elevator/models/Floor.java) · [Request.java](./src/main/java/com/systemdesign/lld/elevator/models/Request.java) |
| `observers` | [Display.java](./src/main/java/com/systemdesign/lld/elevator/observers/Display.java) · [ElevatorObserver.java](./src/main/java/com/systemdesign/lld/elevator/observers/ElevatorObserver.java) |
| `strategies` | [DispatchStrategy.java](./src/main/java/com/systemdesign/lld/elevator/strategies/DispatchStrategy.java) · [NearestElevatorStrategy.java](./src/main/java/com/systemdesign/lld/elevator/strategies/NearestElevatorStrategy.java) · [ZoneBasedStrategy.java](./src/main/java/com/systemdesign/lld/elevator/strategies/ZoneBasedStrategy.java) |
| Main | [ElevatorController.java](./src/main/java/com/systemdesign/lld/elevator/ElevatorController.java) · [ElevatorDemo.java](./src/main/java/com/systemdesign/lld/elevator/ElevatorDemo.java) · [ElevatorSystem.java](./src/main/java/com/systemdesign/lld/elevator/ElevatorSystem.java) |
| Local test | [ElevatorSystemTest.java](./src/test/java/com/systemdesign/lld/elevator/ElevatorSystemTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-elevator-system#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-elevator-system#5-run-and-test)

From this folder, run the local check for **door state transitions** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.elevator.ElevatorSystemTest
java -cp "$classes" com.systemdesign.lld.elevator.ElevatorDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Door state transitions

========== ELEVATOR SYSTEM STARTED ==========
Building: 10 floors, 3 elevators

--- Scenario 1: Hall Button Requests ---
Elevator 1 received request for floor 3
Dispatching Elevator 1 to floor 3 (UP)
Elevator 1 received request for floor 7
Dispatching Elevator 1 to floor 7 (DOWN)
Elevator 1 received request for floor 5
Dispatching Elevator 1 to floor 5 (UP)
Display [Elevator 1]: Floor 2 | Direction: UP
Display [Elevator 1]: Floor 3 | Direction: UP
Elevator 1 arrived at floor 3, opening door
Elevator 1 door closed
Display [Elevator 1]: Floor 4 | Direction: UP
Display [Elevator 1]: Floor 5 | Direction: UP
Elevator 1 arrived at floor 5, opening door
Elevator 1 door closed
Display [Elevator 1]: Floor 6 | Direction: UP
Display [Elevator 1]: Floor 7 | Direction: UP
Elevator 1 arrived at floor 7, opening door

--- Scenario 2: Cabin Button Requests ---
Elevator 1 received request for floor 8
Elevator 1 door closed
Display [Elevator 1]: Floor 8 | Direction: UP
Elevator 1 arrived at floor 8, opening door
Elevator 1 door closed

--- Scenario 3: Rush Hour ---
Dispatching Elevator 2 to floor 1 (UP)
Elevator 2 received request for floor 2
Dispatching Elevator 2 to floor 2 (UP)
Elevator 1 received request for floor 9
Dispatching Elevator 1 to floor 9 (DOWN)
Elevator 1 received request for floor 10
Dispatching Elevator 1 to floor 10 (DOWN)
Display [Elevator 1]: Floor 9 | Direction: UP
Elevator 1 arrived at floor 9, opening door
Display [Elevator 2]: Floor 2 | Direction: UP
Elevator 2 arrived at floor 2, opening door
Elevator 1 door closed
Elevator 2 door closed
Display [Elevator 1]: Floor 10 | Direction: UP
Elevator 1 arrived at floor 10, opening door
Elevator 1 door closed

========== SHUTTING DOWN ==========
Elevator system stopped.
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-elevator-system#6-concurrency-and-thread-safety)

Door operations and elevator methods use instance monitors. Dispatch must account for a moving car while it accepts new stops. Avoid holding a system-wide lock through a trip.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
public synchronized void addRequest(int floor, Direction direction) {
    if (floor == currentFloor) return;
    if (direction == Direction.UP || floor > currentFloor) {
        upRequests.add(floor);
    } else {
        downRequests.add(floor);
    }
}

public synchronized int getNextStop() {
    if (direction == Direction.UP) {
        Integer next = upRequests.ceiling(currentFloor);
        if (next != null) return next;
    }

    return -1;
}
```

```java
public synchronized void requestElevator(int floor, Direction direction) {
    Elevator selected = dispatchStrategy.selectElevator(elevators, floor, direction);
    selected.addRequest(floor, direction);
}
```

```java
public synchronized void moveToFloor(int floor) {
    this.currentFloor = floor;
    notifyObservers();
}

public synchronized int getCurrentFloor() {
    return currentFloor;
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-elevator-system#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Express and Zoned Elevators</summary>

```java
class ExpressZoneStrategy implements DispatchStrategy {
    private final int minFloor;
    private final DispatchStrategy delegate;

    public Elevator selectElevator(List<Elevator> elevators, int floor, Direction direction) {
        if (floor >= minFloor) {
            return delegate.selectElevator(elevators, floor, direction);
        }

        throw new ElevatorException("Floor " + floor + " not served by express bank");
    }
}
```

</details>

<details>
<summary>Priority and VIP Requests</summary>

```java
private final Deque<Integer> priorityStops = new ArrayDeque<>();

public synchronized void addPriorityRequest(int floor) {
    priorityStops.addLast(floor);
}

public synchronized int getNextStop() {
    if (!priorityStops.isEmpty()) {
        return priorityStops.peekFirst();
    }

    return -1;
}
```

</details>

<details>
<summary>Maintenance Mode</summary>

```java
public synchronized void enterMaintenance() {

    this.state = ElevatorState.OUT_OF_SERVICE;
    upRequests.clear();
    downRequests.clear();
    setDirection(Direction.IDLE);
}

public synchronized void exitMaintenance() {
    this.state = ElevatorState.IDLE;
}
```

</details>

<details>
<summary>Energy-Saving Idle Parking</summary>

```java
interface IdleParkingPolicy {
    int parkingFloor(int currentFloor);
}

if (!elevator.hasRequests()) {
    int home = parkingPolicy.parkingFloor(elevator.getCurrentFloor());
    if (home != elevator.getCurrentFloor()) {
        elevator.addRequest(home, Direction.IDLE);
    }
}
```

</details>
