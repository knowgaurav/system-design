# Design Cricinfo

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Ball events, innings transitions

Track runs, wickets and legal balls for two limited-overs innings. A chase ends as soon as the target is passed.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class CricinfoDemo {
        +main()
    }
    class CricInfoService {
        +observe()
        +start()
        +ball()
        +career()
    }
    class Match {
        +record()
        +scores()
        +deliveries()
        +result()
    }
    class Ball {
        +of()
    }
    class ScorecardDisplay {
        +update()
    }
    class T20FormatStrategy {
        +overs()
    }
    class LiveState {
        +name()
        +allows()
    }
    class Wicket
    CricinfoDemo ..> CricInfoService
    CricinfoDemo ..> Ball
    CricinfoDemo ..> ScorecardDisplay
    CricinfoDemo ..> T20FormatStrategy
    CricInfoService ..> Match
    CricInfoService ..> Ball
    Match ..> Ball
    Match ..> LiveState
    Ball ..> Wicket
```

### Rules and scope

Each delivery supplies total runs, whether it counts towards the over and whether a wicket fell. The scorecard uses six legal balls per over and ten wickets per innings. Player statistics are omitted.

## Complexity and Trade-offs

Recording a delivery costs amortized O(1). Keeping B events takes O(B) space and allows callers to retrieve a chronological snapshot.

## Extensions

Parallel matches, live commentary, player career totals and tournament standings.

A two-innings match awards two points for a win and one each for a tie. The caller identifies the striker and credited bowler on each delivery.

## Concurrency and Thread Safety

Match updates and career totals commit together. Listeners receive a snapshot outside the service lock. A completed match contributes to the table only once.

## Test Coverage

- **Behavior**  [`wideAndChase`](./src/test/java/com/systemdesign/lld/cricinfo/CricketMatchTest.java), [`allOutTie`](./src/test/java/com/systemdesign/lld/cricinfo/CricketMatchTest.java), [`defendedScore`](./src/test/java/com/systemdesign/lld/cricinfo/CricketMatchTest.java), [`table`](./src/test/java/com/systemdesign/lld/cricinfo/CricketMatchTest.java), [`subscriptionSnapshot`](./src/test/java/com/systemdesign/lld/cricinfo/CricketMatchTest.java), [`matchObservers`](./src/test/java/com/systemdesign/lld/cricinfo/CricketMatchTest.java)
- **Concurrency**  [`parallelMatches`](./src/main/java/com/systemdesign/lld/cricinfo/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`CommentaryManager.java`](./src/main/java/com/systemdesign/lld/cricinfo/CommentaryManager.java)
- [`CricInfoService.java`](./src/main/java/com/systemdesign/lld/cricinfo/CricInfoService.java)
- [`CricinfoDemo.java`](./src/main/java/com/systemdesign/lld/cricinfo/CricinfoDemo.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/cricinfo/concurrency/ConcurrencyDemo.java)

**enums**

- [`ExtraType.java`](./src/main/java/com/systemdesign/lld/cricinfo/enums/ExtraType.java)
- [`MatchStatus.java`](./src/main/java/com/systemdesign/lld/cricinfo/enums/MatchStatus.java)
- [`PlayerRole.java`](./src/main/java/com/systemdesign/lld/cricinfo/enums/PlayerRole.java)
- [`WicketType.java`](./src/main/java/com/systemdesign/lld/cricinfo/enums/WicketType.java)

**models**

- [`Ball.java`](./src/main/java/com/systemdesign/lld/cricinfo/models/Ball.java)
- [`Innings.java`](./src/main/java/com/systemdesign/lld/cricinfo/models/Innings.java)
- [`Match.java`](./src/main/java/com/systemdesign/lld/cricinfo/models/Match.java)
- [`Player.java`](./src/main/java/com/systemdesign/lld/cricinfo/models/Player.java)
- [`PlayerStats.java`](./src/main/java/com/systemdesign/lld/cricinfo/models/PlayerStats.java)
- [`Team.java`](./src/main/java/com/systemdesign/lld/cricinfo/models/Team.java)
- [`Wicket.java`](./src/main/java/com/systemdesign/lld/cricinfo/models/Wicket.java)

**observers**

- [`CommentaryDisplay.java`](./src/main/java/com/systemdesign/lld/cricinfo/observers/CommentaryDisplay.java)
- [`MatchObserver.java`](./src/main/java/com/systemdesign/lld/cricinfo/observers/MatchObserver.java)
- [`ScorecardDisplay.java`](./src/main/java/com/systemdesign/lld/cricinfo/observers/ScorecardDisplay.java)
- [`UserNotifier.java`](./src/main/java/com/systemdesign/lld/cricinfo/observers/UserNotifier.java)

**repositories**

- [`MatchRepository.java`](./src/main/java/com/systemdesign/lld/cricinfo/repositories/MatchRepository.java)

**states**

- [`FinishedState.java`](./src/main/java/com/systemdesign/lld/cricinfo/states/FinishedState.java)
- [`InBreakState.java`](./src/main/java/com/systemdesign/lld/cricinfo/states/InBreakState.java)
- [`LiveState.java`](./src/main/java/com/systemdesign/lld/cricinfo/states/LiveState.java)
- [`MatchState.java`](./src/main/java/com/systemdesign/lld/cricinfo/states/MatchState.java)
- [`ScheduledState.java`](./src/main/java/com/systemdesign/lld/cricinfo/states/ScheduledState.java)

**strategy**

- [`MatchFormatStrategy.java`](./src/main/java/com/systemdesign/lld/cricinfo/strategy/MatchFormatStrategy.java)
- [`ODIFormatStrategy.java`](./src/main/java/com/systemdesign/lld/cricinfo/strategy/ODIFormatStrategy.java)
- [`T20FormatStrategy.java`](./src/main/java/com/systemdesign/lld/cricinfo/strategy/T20FormatStrategy.java)

**tests**

- [`CricketMatchTest.java`](./src/test/java/com/systemdesign/lld/cricinfo/CricketMatchTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.cricinfo.CricketMatchTest
java -cp out com.systemdesign.lld.cricinfo.CricinfoDemo
java -cp out com.systemdesign.lld.cricinfo.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] wideAndChase
  [PASS] allOutTie
  [PASS] defendedScore
  [PASS] table
  [PASS] subscriptionSnapshot
  [PASS] parallelMatches
  [PASS] matchObservers
Results: 7 passed, 0 failed
[Innings[team=Red, runs=4, wickets=0, balls=1]]
[Tia to Ali 4]
Verified parallelMatches
```
