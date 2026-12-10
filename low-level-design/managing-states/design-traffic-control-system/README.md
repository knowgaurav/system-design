# Design Traffic Control System

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `State`, `Intersection coordination`, `Observer`

`TrafficLight` manages a single signal. `IntersectionController` coordinates the permitted directions across lights. `CentralMonitor` observes changes across intersections.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-traffic-control-system#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  North–south is green when an eastbound emergency request arrives. End the current green safely, complete the clearance transition, then admit east–west traffic.

**Trace the demo** · [TrafficSystemDemo](./src/main/java/com/systemdesign/lld/traffic/TrafficSystemDemo.java)

The two intersections can start their cycles independently. Follow the messages for just one intersection to check that the two directions take turns.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why use two levels of state?** | `SignalState` controls a lamp’s next color. `IntersectionState` prevents two conflicting directions from having permission to proceed at once. |
| **Where should sensors influence timing?** | Adjust the controller’s green duration. Preserve yellow clearance and the rule that conflicting directions cannot be green together. |
| **Can two threads switch lights independently?** | They could both observe red and grant green. Serialize the whole phase change at the intersection, then publish a consistent result to observers. |
| **How does a crossing request affect the next phase?** | Record it until the intersection reaches a safe transition. Keep conflicting vehicle signals red through the pedestrian interval. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class Direction {
        <<enumeration>>
        NORTH
        SOUTH
        EAST
        WEST
    }

    class LightColor {
        <<enumeration>>
        GREEN
        YELLOW
        RED
    }

    class SignalState {
        <<interface>>
        +handle(TrafficLight context) void
    }

    class GreenState {
        +handle(TrafficLight context) void
    }

    class YellowState {
        +handle(TrafficLight context) void
    }

    class RedState {
        +handle(TrafficLight context) void
    }

    class IntersectionState {
        <<interface>>
        +handle(IntersectionController context) void
    }

    class NorthSouthGreenState {
        +handle(IntersectionController context) void
    }

    class EastWestGreenState {
        +handle(IntersectionController context) void
    }

    class TrafficObserver {
        <<interface>>
        +update(int intersectionId, Direction direction, LightColor color) void
    }

    class CentralMonitor {
        +update(int intersectionId, Direction direction, LightColor color) void
    }

    class TrafficLight {
        -Direction direction
        -LightColor currentColor
        -SignalState currentState
        -SignalState nextState
        -List~TrafficObserver~ observers
        -int intersectionId
        +startGreen() void
        +transition() void
        +setNextState(SignalState state) void
        +addObserver(TrafficObserver observer) void
        +removeObserver(TrafficObserver observer) void
    }

    class IntersectionController {
        -int id
        -Map~Direction, TrafficLight~ trafficLights
        -IntersectionState currentState
        -long greenDuration
        -long yellowDuration
        -boolean running
        +getLight(Direction direction) TrafficLight
        +setState(IntersectionState state) void
        +start() void
        +stop() void
        +run() void
    }

    class Builder {
        -int id
        -long greenDuration
        -long yellowDuration
        -List~TrafficObserver~ observers
        +withDurations(long green, long yellow) Builder
        +addObserver(TrafficObserver observer) Builder
        +build() IntersectionController
    }

    class TrafficControlSystem {
        -TrafficControlSystem INSTANCE
        -List~IntersectionController~ intersections
        -ExecutorService executorService
        +getInstance() TrafficControlSystem
        +addIntersection(int intersectionId, int greenDuration, int yellowDuration) void
        +startSystem() void
        +stopSystem() void
    }

    SignalState <|.. GreenState
    SignalState <|.. YellowState
    SignalState <|.. RedState
    IntersectionState <|.. NorthSouthGreenState
    IntersectionState <|.. EastWestGreenState
    TrafficObserver <|.. CentralMonitor
    TrafficLight o--> SignalState : currentState
    TrafficLight o--> TrafficObserver : observers
    TrafficLight --> Direction
    TrafficLight --> LightColor
    IntersectionController o--> IntersectionState : currentState
    IntersectionController *--> TrafficLight : trafficLights
    Builder ..> IntersectionController : builds
    TrafficControlSystem *--> IntersectionController : intersections
    TrafficControlSystem ..> Builder : uses
    GreenState ..> TrafficLight
    YellowState ..> TrafficLight
    RedState ..> TrafficLight
    NorthSouthGreenState ..> IntersectionController
    EastWestGreenState ..> IntersectionController
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Get a directional light | $O(1)$ | $O(1)$ | Expected lookup by direction. |
| Apply a phase | $O(D)$ | $O(1)$ | Update D directional lights, excluding callbacks. |

---

## Project Layout

```text
design-traffic-control-system/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/traffic/
    │   ├── enums/
    │   │   ├── Direction.java                 # NORTH, SOUTH, EAST, WEST
    │   │   └── LightColor.java                # GREEN, YELLOW, RED
    │   ├── observer/
    │   │   ├── CentralMonitor.java            # TrafficObserver · update()
    │   │   └── TrafficObserver.java           # update()
    │   ├── states/
    │   │   ├── intersection/
    │   │   │   ├── EastWestGreenState.java    # IntersectionState · handle()
    │   │   │   ├── NorthSouthGreenState.java  # IntersectionState · handle()
    │   │   │   └── YellowState.java           # Advance one intersection phase
    │   │   └── light/
    │   │       ├── GreenState.java            # SignalState · handle()
    │   │       ├── RedState.java              # SignalState · handle()
    │   │       ├── SignalState.java           # handle()
    │   │       └── YellowState.java           # SignalState · handle()
    │   ├── IntersectionController.java        # Runnable · start(), stop()
    │   ├── TrafficControlSystem.java          # addIntersection(), startSystem()
    │   ├── TrafficLight.java                  # startGreen(), transition()
    │   └── TrafficSystemDemo.java             # Run the course scenarios
    └── test/java/com/systemdesign/lld/traffic/
        └── TrafficControllerTest.java         # Light cycle from red back to red
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `enums` | [Direction.java](./src/main/java/com/systemdesign/lld/traffic/enums/Direction.java) · [LightColor.java](./src/main/java/com/systemdesign/lld/traffic/enums/LightColor.java) |
| `observer` | [CentralMonitor.java](./src/main/java/com/systemdesign/lld/traffic/observer/CentralMonitor.java) · [TrafficObserver.java](./src/main/java/com/systemdesign/lld/traffic/observer/TrafficObserver.java) |
| `states/intersection` | [EastWestGreenState.java](./src/main/java/com/systemdesign/lld/traffic/states/intersection/EastWestGreenState.java) · [NorthSouthGreenState.java](./src/main/java/com/systemdesign/lld/traffic/states/intersection/NorthSouthGreenState.java) · [YellowState.java](./src/main/java/com/systemdesign/lld/traffic/states/intersection/YellowState.java) |
| `states/light` | [GreenState.java](./src/main/java/com/systemdesign/lld/traffic/states/light/GreenState.java) · [RedState.java](./src/main/java/com/systemdesign/lld/traffic/states/light/RedState.java) · [SignalState.java](./src/main/java/com/systemdesign/lld/traffic/states/light/SignalState.java) · [YellowState.java](./src/main/java/com/systemdesign/lld/traffic/states/light/YellowState.java) |
| Main | [IntersectionController.java](./src/main/java/com/systemdesign/lld/traffic/IntersectionController.java) · [TrafficControlSystem.java](./src/main/java/com/systemdesign/lld/traffic/TrafficControlSystem.java) · [TrafficLight.java](./src/main/java/com/systemdesign/lld/traffic/TrafficLight.java) · [TrafficSystemDemo.java](./src/main/java/com/systemdesign/lld/traffic/TrafficSystemDemo.java) |
| Local test | [TrafficControllerTest.java](./src/test/java/com/systemdesign/lld/traffic/TrafficControllerTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-traffic-control-system#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-traffic-control-system#5-run-and-test)

The course file `states/intersection/YellowState.java` declares `IntersectionState`. The actual `YellowState` is under `states/light/`.

From this folder, run the local check for **light cycle from red back to red** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.traffic.TrafficControllerTest
java -cp "$classes" com.systemdesign.lld.traffic.TrafficSystemDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Light cycle from red back to red

--- Starting Traffic Control System ---

--- INTERSECTION 1: Cycle Start -> North-South GREEN ---

--- INTERSECTION 2: Cycle Start -> North-South GREEN ---
[MONITOR] Intersection 1: Light for NORTH direction changed to GREEN.
[MONITOR] Intersection 1: Light for SOUTH direction changed to GREEN.
[MONITOR] Intersection 2: Light for NORTH direction changed to GREEN.
[MONITOR] Intersection 2: Light for SOUTH direction changed to GREEN.
[MONITOR] Intersection 1: Light for NORTH direction changed to YELLOW.
[MONITOR] Intersection 1: Light for SOUTH direction changed to YELLOW.
[MONITOR] Intersection 2: Light for NORTH direction changed to YELLOW.
[MONITOR] Intersection 2: Light for SOUTH direction changed to YELLOW.
[MONITOR] Intersection 1: Light for NORTH direction changed to RED.
[MONITOR] Intersection 1: Light for SOUTH direction changed to RED.

--- INTERSECTION 1: Cycle -> East-West GREEN ---
[MONITOR] Intersection 1: Light for EAST direction changed to GREEN.
[MONITOR] Intersection 1: Light for WEST direction changed to GREEN.
[MONITOR] Intersection 2: Light for NORTH direction changed to RED.
[MONITOR] Intersection 2: Light for SOUTH direction changed to RED.

--- INTERSECTION 2: Cycle -> East-West GREEN ---
[MONITOR] Intersection 2: Light for EAST direction changed to GREEN.
[MONITOR] Intersection 2: Light for WEST direction changed to GREEN.
[MONITOR] Intersection 1: Light for EAST direction changed to YELLOW.
[MONITOR] Intersection 1: Light for WEST direction changed to YELLOW.
[MONITOR] Intersection 1: Light for EAST direction changed to RED.
[MONITOR] Intersection 1: Light for WEST direction changed to RED.

--- INTERSECTION 1: Cycle Start -> North-South GREEN ---
[MONITOR] Intersection 1: Light for NORTH direction changed to GREEN.
[MONITOR] Intersection 1: Light for SOUTH direction changed to GREEN.
[MONITOR] Intersection 2: Light for EAST direction changed to YELLOW.
[MONITOR] Intersection 2: Light for WEST direction changed to YELLOW.
[MONITOR] Intersection 2: Light for EAST direction changed to RED.
[MONITOR] Intersection 2: Light for WEST direction changed to RED.

--- INTERSECTION 2: Cycle Start -> North-South GREEN ---
[MONITOR] Intersection 2: Light for NORTH direction changed to GREEN.
[MONITOR] Intersection 2: Light for SOUTH direction changed to GREEN.
[MONITOR] Intersection 1: Light for NORTH direction changed to YELLOW.
[MONITOR] Intersection 1: Light for SOUTH direction changed to YELLOW.
[MONITOR] Intersection 1: Light for NORTH direction changed to RED.
[MONITOR] Intersection 1: Light for SOUTH direction changed to RED.

--- INTERSECTION 1: Cycle -> East-West GREEN ---
[MONITOR] Intersection 1: Light for EAST direction changed to GREEN.
[MONITOR] Intersection 1: Light for WEST direction changed to GREEN.
[MONITOR] Intersection 2: Light for NORTH direction changed to YELLOW.
[MONITOR] Intersection 2: Light for SOUTH direction changed to YELLOW.
[MONITOR] Intersection 2: Light for NORTH direction changed to RED.
[MONITOR] Intersection 2: Light for SOUTH direction changed to RED.

--- INTERSECTION 2: Cycle -> East-West GREEN ---
[MONITOR] Intersection 2: Light for EAST direction changed to GREEN.
[MONITOR] Intersection 2: Light for WEST direction changed to GREEN.
[MONITOR] Intersection 1: Light for EAST direction changed to YELLOW.
[MONITOR] Intersection 1: Light for WEST direction changed to YELLOW.
[MONITOR] Intersection 1: Light for EAST direction changed to RED.
[MONITOR] Intersection 1: Light for WEST direction changed to RED.

--- INTERSECTION 1: Cycle Start -> North-South GREEN ---
[MONITOR] Intersection 1: Light for NORTH direction changed to GREEN.
[MONITOR] Intersection 1: Light for SOUTH direction changed to GREEN.
[MONITOR] Intersection 2: Light for EAST direction changed to YELLOW.
[MONITOR] Intersection 2: Light for WEST direction changed to YELLOW.
[MONITOR] Intersection 1: Light for NORTH direction changed to YELLOW.
[MONITOR] Intersection 1: Light for SOUTH direction changed to YELLOW.
[MONITOR] Intersection 2: Light for EAST direction changed to RED.
[MONITOR] Intersection 2: Light for WEST direction changed to RED.

--- INTERSECTION 2: Cycle Start -> North-South GREEN ---
[MONITOR] Intersection 2: Light for NORTH direction changed to GREEN.
[MONITOR] Intersection 2: Light for SOUTH direction changed to GREEN.
[MONITOR] Intersection 1: Light for NORTH direction changed to RED.
[MONITOR] Intersection 1: Light for SOUTH direction changed to RED.

--- INTERSECTION 1: Cycle -> East-West GREEN ---
[MONITOR] Intersection 1: Light for EAST direction changed to GREEN.
[MONITOR] Intersection 1: Light for WEST direction changed to GREEN.
[MONITOR] Intersection 1: Light for EAST direction changed to YELLOW.
[MONITOR] Intersection 1: Light for WEST direction changed to YELLOW.
[MONITOR] Intersection 2: Light for NORTH direction changed to YELLOW.
[MONITOR] Intersection 2: Light for SOUTH direction changed to YELLOW.
[MONITOR] Intersection 1: Light for EAST direction changed to RED.
[MONITOR] Intersection 1: Light for WEST direction changed to RED.

--- INTERSECTION 1: Cycle Start -> North-South GREEN ---
[MONITOR] Intersection 1: Light for NORTH direction changed to GREEN.
[MONITOR] Intersection 1: Light for SOUTH direction changed to GREEN.
[MONITOR] Intersection 2: Light for NORTH direction changed to RED.
[MONITOR] Intersection 2: Light for SOUTH direction changed to RED.

--- INTERSECTION 2: Cycle -> East-West GREEN ---
[MONITOR] Intersection 2: Light for EAST direction changed to GREEN.
[MONITOR] Intersection 2: Light for WEST direction changed to GREEN.
[MONITOR] Intersection 1: Light for NORTH direction changed to YELLOW.
[MONITOR] Intersection 1: Light for SOUTH direction changed to YELLOW.
[MONITOR] Intersection 1: Light for NORTH direction changed to RED.
[MONITOR] Intersection 1: Light for SOUTH direction changed to RED.

--- INTERSECTION 1: Cycle -> East-West GREEN ---
[MONITOR] Intersection 1: Light for EAST direction changed to GREEN.
[MONITOR] Intersection 1: Light for WEST direction changed to GREEN.
[MONITOR] Intersection 2: Light for EAST direction changed to YELLOW.
[MONITOR] Intersection 2: Light for WEST direction changed to YELLOW.

--- Shutting Down Traffic Control System ---
[MONITOR] Intersection 2: Light for EAST direction changed to RED.
[MONITOR] Intersection 2: Light for WEST direction changed to RED.
[MONITOR] Intersection 1: Light for EAST direction changed to YELLOW.
[MONITOR] Intersection 1: Light for WEST direction changed to YELLOW.
[MONITOR] Intersection 1: Light for EAST direction changed to RED.
[MONITOR] Intersection 1: Light for WEST direction changed to RED.
All intersections stopped. System shut down.
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-traffic-control-system#6-concurrency-and-thread-safety)

Each intersection has a controller. The volatile running flag makes a stop request visible to its worker. The controller must coordinate opposing lights so both directions never become green together.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
class IntersectionController implements Runnable {
    private final Object phaseLock = new Object();

    @Override
    public void run() {
        while (running) {
            try {

                synchronized (phaseLock) {
                    currentState.handle(this);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                running = false;
            }
        }
    }

    public void forceState(IntersectionState state) {
        synchronized (phaseLock) {
            setState(state);
        }
    }
}
```

```java
class TrafficLight {

    private final List<TrafficObserver> observers = new CopyOnWriteArrayList<>();

    public void addObserver(TrafficObserver observer) {
        observers.add(observer);
    }

    public void removeObserver(TrafficObserver observer) {
        observers.remove(observer);
    }

    private void notifyObservers() {

        for (TrafficObserver observer : observers) {
            observer.update(intersectionId, direction, currentColor);
        }
    }
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-traffic-control-system#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Emergency Vehicle Preemption</summary>

```java
class EmergencyPreemptionState implements IntersectionState {
    private final Direction emergencyDirection;

    public EmergencyPreemptionState(Direction emergencyDirection) {
        this.emergencyDirection = emergencyDirection;
    }

    @Override
    public void handle(IntersectionController context) throws InterruptedException {

        for (Direction d : Direction.values()) {
            context.getLight(d).setColor(LightColor.RED);
        }
        context.getLight(emergencyDirection).startGreen();

        while (context.isPreemptionActive()) {
            Thread.sleep(200);
        }
        context.setState(new NorthSouthGreenState());
    }
}
```

</details>

<details>
<summary>Adaptive Sensor-Based Timing</summary>

```java
interface TimingStrategy {
    long greenDurationFor(Direction direction, int waitingVehicles);
}

class SensorBasedTimingStrategy implements TimingStrategy {
    private final long base;
    private final long perVehicle;
    private final long max;

    public SensorBasedTimingStrategy(long base, long perVehicle, long max) {
        this.base = base;
        this.perVehicle = perVehicle;
        this.max = max;
    }

    @Override
    public long greenDurationFor(Direction direction, int waitingVehicles) {
        return Math.min(base + perVehicle * waitingVehicles, max);
    }
}
```

</details>

<details>
<summary>Pedestrian Crossing Requests</summary>

```java
enum WalkSignal { WALK, DONT_WALK, FLASHING }

class PedestrianPhaseState implements IntersectionState {
    @Override
    public void handle(IntersectionController context) throws InterruptedException {

        for (Direction d : Direction.values()) {
            context.getLight(d).setColor(LightColor.RED);
        }
        context.setWalkSignal(WalkSignal.WALK);
        Thread.sleep(context.getWalkDuration());
        context.setWalkSignal(WalkSignal.FLASHING);
        Thread.sleep(context.getClearanceDuration());
        context.setWalkSignal(WalkSignal.DONT_WALK);
        context.clearWalkRequest();
        context.setState(new NorthSouthGreenState());
    }
}
```

</details>
