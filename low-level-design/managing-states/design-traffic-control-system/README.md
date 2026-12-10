# Design Traffic Control System

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** State machine, timed phases

Cycle two perpendicular traffic flows through green, yellow and a clearance period with both signals red.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class TrafficSystemDemo {
        +main()
    }
    class TrafficControlSystem {
        +observe()
        +emergency()
        +pedestrian()
        +sensors()
    }
    class IntersectionController {
        +northSouth()
        +eastWest()
        +remaining()
        +tick()
    }
    class CentralMonitor {
        +accept()
        +last()
    }
    class Timing
    class LightColor
    class TrafficLight {
        +advance()
        +color()
    }
    class RedState {
        +color()
        +next()
    }
    TrafficSystemDemo ..> TrafficControlSystem
    TrafficSystemDemo ..> CentralMonitor
    TrafficSystemDemo ..> Timing
    TrafficControlSystem ..> IntersectionController
    TrafficControlSystem ..> Timing
    TrafficControlSystem ..> LightColor
    IntersectionController ..> LightColor
    CentralMonitor ..> TrafficControlSystem
    CentralMonitor ..> LightColor
    TrafficLight ..> LightColor
    TrafficLight ..> RedState
    RedState ..> LightColor
```

### Rules and scope

Only one axis can show a non-red signal. Each tick consumes one unit of the configured duration. The active axis switches after clearance ends.

## Complexity and Trade-offs

The controller stores one phase, axis and countdown, so transitions use O(1) time and space. Independent turns and pedestrian phases would need additional states.

## Extensions

Emergency preemption, sensor-based durations, pedestrian crossings and signal observers.

Preemption shortens the active green but preserves yellow and all-red clearance. A requested pedestrian phase precedes the next vehicle green. Sensor input is sampled once per green.

## Concurrency and Thread Safety

Transitions produce one immutable two-axis snapshot. Observers use a copy-on-write list and run after unlocking, so adding an observer cannot break a broadcast.

## Test Coverage

- **Behavior**  [`cycle`](./src/test/java/com/systemdesign/lld/traffic/TrafficControllerTest.java), [`exclusivePhases`](./src/test/java/com/systemdesign/lld/traffic/TrafficControllerTest.java), [`fullCycle`](./src/test/java/com/systemdesign/lld/traffic/TrafficControllerTest.java), [`safePreemption`](./src/test/java/com/systemdesign/lld/traffic/TrafficControllerTest.java), [`adaptiveGreen`](./src/test/java/com/systemdesign/lld/traffic/TrafficControllerTest.java), [`signalCycle`](./src/test/java/com/systemdesign/lld/traffic/TrafficControllerTest.java)
- **Concurrency**  [`observerRace`](./src/main/java/com/systemdesign/lld/traffic/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`IntersectionController.java`](./src/main/java/com/systemdesign/lld/traffic/IntersectionController.java)
- [`TrafficControlSystem.java`](./src/main/java/com/systemdesign/lld/traffic/TrafficControlSystem.java)
- [`TrafficLight.java`](./src/main/java/com/systemdesign/lld/traffic/TrafficLight.java)
- [`TrafficSystemDemo.java`](./src/main/java/com/systemdesign/lld/traffic/TrafficSystemDemo.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/traffic/concurrency/ConcurrencyDemo.java)

**enums**

- [`Direction.java`](./src/main/java/com/systemdesign/lld/traffic/enums/Direction.java)
- [`LightColor.java`](./src/main/java/com/systemdesign/lld/traffic/enums/LightColor.java)

**extensions**

- [`Timing.java`](./src/main/java/com/systemdesign/lld/traffic/extensions/Timing.java)

**observer**

- [`CentralMonitor.java`](./src/main/java/com/systemdesign/lld/traffic/observer/CentralMonitor.java)
- [`TrafficObserver.java`](./src/main/java/com/systemdesign/lld/traffic/observer/TrafficObserver.java)

**states/intersection**

- [`EastWestGreenState.java`](./src/main/java/com/systemdesign/lld/traffic/states/intersection/EastWestGreenState.java)
- [`NorthSouthGreenState.java`](./src/main/java/com/systemdesign/lld/traffic/states/intersection/NorthSouthGreenState.java)
- [`YellowState.java`](./src/main/java/com/systemdesign/lld/traffic/states/intersection/YellowState.java)

**states/light**

- [`GreenState.java`](./src/main/java/com/systemdesign/lld/traffic/states/light/GreenState.java)
- [`RedState.java`](./src/main/java/com/systemdesign/lld/traffic/states/light/RedState.java)
- [`SignalState.java`](./src/main/java/com/systemdesign/lld/traffic/states/light/SignalState.java)
- [`YellowState.java`](./src/main/java/com/systemdesign/lld/traffic/states/light/YellowState.java)

**tests**

- [`TrafficControllerTest.java`](./src/test/java/com/systemdesign/lld/traffic/TrafficControllerTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.traffic.TrafficControllerTest
java -cp out com.systemdesign.lld.traffic.TrafficSystemDemo
java -cp out com.systemdesign.lld.traffic.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] cycle
  [PASS] exclusivePhases
  [PASS] fullCycle
  [PASS] safePreemption
  [PASS] adaptiveGreen
  [PASS] observerRace
  [PASS] signalCycle
Results: 7 passed, 0 failed
Lights[north=YELLOW, east=RED, walk=false]
Lights[north=YELLOW, east=RED, walk=false]
Lights[north=RED, east=RED, walk=false]
Lights[north=RED, east=RED, walk=true]
Lights[north=RED, east=RED, walk=true]
Lights[north=RED, east=RED, walk=true]
Lights[north=RED, east=RED, walk=false]
Lights[north=RED, east=RED, walk=false]
Lights[north=RED, east=GREEN, walk=false]
Lights[north=RED, east=GREEN, walk=false]
Lights[north=RED, east=GREEN, walk=false]
Verified observerRace
```
