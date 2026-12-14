# Design Cricinfo

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Match State`, `Format Strategy`, `Ball events`, `Observer`

`Match` controls the current `Innings`. Each `Ball` contributes to the team score and player statistics. `MatchFormatStrategy` captures format rules, and observers consume updates for commentary and scorecards.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-cricinfo#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

> **Source note**  The inline listing omits accessors used by the demo. The local `Ball`, `Innings`, `Team`, `Match`, `Player`, `PlayerStats` and `Wicket` models supply the missing accessors. Their bodies could not all be checked against the editor.

**Walkthrough**  A wide arrives after five legal balls. Runs increase but the over still needs a legal delivery. The next legal ball completes the over.

**Trace the demo** · [CricinfoDemo](./src/main/java/com/systemdesign/lld/cricinfo/CricinfoDemo.java)

The opening delivery adds two runs. The scorecard reports 2/0 after 0.1 overs. Here 0.1 denotes one legal delivery, not a tenth of an over.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why distinguish deliveries from legal balls?** | A delivery can affect runs without advancing the legal ball count. Computing overs from the raw list length would finish some overs too early. |
| **Why separate match format and state?** | The format defines how the match is played. The state decides whether a ball may be processed now, such as during live play or an innings break. |
| **How can the scorecard avoid a partially applied delivery?** | Commit the ball, score, wickets and player figures together for one match. Give observers a consistent view of that update. |
| **When should a match affect standings?** | Apply the result once when the match reaches its finished state. Replaying the commentary or refreshing a scorecard should leave tournament points unchanged. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class MatchStatus {
        <<enumeration>>
        SCHEDULED
        LIVE
        IN_BREAK
        FINISHED
        ABANDONED
    }

    class PlayerRole {
        <<enumeration>>
        BATSMAN
        BOWLER
        ALL_ROUNDER
        WICKET_KEEPER
    }

    class WicketType {
        <<enumeration>>
        BOWLED
        CAUGHT
        LBW
        RUN_OUT
        STUMPED
        HIT_WICKET
    }

    class ExtraType {
        <<enumeration>>
        WIDE
        NO_BALL
        BYE
        LEG_BYE
    }

    class PlayerStats {
        -int runs
        -int ballsPlayed
        -int wickets
        -int runsConceded
        -int ballsBowled
        +updateRuns(int runScored) void
        +incrementBallsPlayed() void
        +incrementWickets() void
        +addRunsConceded(int runs) void
        +incrementBallsBowled() void
    }

    class Player {
        -String id
        -String name
        -PlayerRole role
        -PlayerStats stats
    }

    class Team {
        -String id
        -String name
        -List~Player~ players
    }

    class Wicket {
        -WicketType wicketType
        -Player playerOut
        -Player caughtBy
        -Player runoutBy
    }

    class Ball {
        -int ballNumber
        -Player bowledBy
        -Player facedBy
        -int runsScored
        -Wicket wicket
        -ExtraType extraType
        -String commentary
        +isWicket() boolean
        +isBoundary() boolean
    }

    class Innings {
        -Team battingTeam
        -Team bowlingTeam
        -int score
        -int wickets
        -List~Ball~ balls
        -Map~Player, PlayerStats~ playerStats
        +addBall(Ball ball) void
        +printPlayerStats() void
        +getOvers() double
    }

    class Match {
        -String id
        -Team team1
        -Team team2
        -MatchFormatStrategy formatStrategy
        -List~Innings~ innings
        -MatchState currentState
        -MatchStatus currentStatus
        -List~MatchObserver~ observers
        -Team winner
        -String resultMessage
        +processBall(Ball ball) void
        +startNextInnings() void
        +createNewInnings() void
        +addObserver(MatchObserver observer) void
        +notifyObservers(Ball ball) void
        +getCurrentInnings() Innings
    }

    class MatchFormatStrategy {
        <<interface>>
        +getTotalInnings() int
        +getTotalOvers() int
        +getFormatName() String
    }

    class T20FormatStrategy

    class ODIFormatStrategy

    class MatchState {
        <<interface>>
        +processBall(Match match, Ball ball) void
        +startNextInnings(Match match) void
    }

    class ScheduledState

    class InBreakState

    class FinishedState

    class LiveState

    class MatchObserver {
        <<interface>>
        +update(Match match, Ball lastBall) void
    }

    class CommentaryDisplay

    class UserNotifier

    class ScorecardDisplay

    class CommentaryManager {
        -CommentaryManager instance
        +getInstance() CommentaryManager
        +generateCommentary(Ball ball) String
    }

    class MatchRepository {
        -Map~String, Match~ matches
        +save(Match match) void
        +findById(String id) Optional~Match~
    }

    class CricInfoService {
        -CricInfoService instance
        -MatchRepository matchRepository
        +getInstance() CricInfoService
        +createMatch(Team team1, Team team2, MatchFormatStrategy format) Match
        +processBallUpdate(String matchId, Ball ball) void
        +subscribeToMatch(String matchId, MatchObserver observer) void
        +addPlayer(String playerId, String playerName, PlayerRole playerRole) Player
    }

    class TestFormatStrategy

    Player *-- PlayerStats
    Player --> PlayerRole
    Team o--> Player
    Wicket --> WicketType
    Wicket --> Player
    Ball --> Player
    Ball o--> Wicket
    Ball --> ExtraType
    Innings o--> Team
    Innings *-- Ball
    Innings *-- PlayerStats
    Match o--> Team
    Match *-- Innings
    Match --> MatchFormatStrategy
    Match --> MatchState
    Match --> MatchStatus
    Match o--> MatchObserver
    MatchFormatStrategy <|.. T20FormatStrategy
    MatchFormatStrategy <|.. ODIFormatStrategy
    MatchFormatStrategy <|.. TestFormatStrategy
    MatchState <|.. ScheduledState
    MatchState <|.. InBreakState
    MatchState <|.. FinishedState
    MatchState <|.. LiveState
    MatchObserver <|.. CommentaryDisplay
    MatchObserver <|.. UserNotifier
    MatchObserver <|.. ScorecardDisplay
    LiveState ..> Innings : processes
    LiveState ..> CommentaryManager : uses
    CommentaryManager ..> Ball
    MatchRepository ..> Match
    CricInfoService *-- MatchRepository
    CricInfoService ..> Match : manages
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Append a ball | $O(1)$ | $O(1)$ | Amortized list append and expected player lookups. |
| Read the ball history | $O(B)$ | $O(B)$ | Copy B deliveries for a stable snapshot. |

---

## Project Layout

```text
design-cricinfo/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/cricinfo/
    │   ├── enums/
    │   │   ├── ExtraType.java            # WIDE, NO_BALL, BYE, LEG_BYE
    │   │   ├── MatchStatus.java          # SCHEDULED, LIVE, IN_BREAK, FINISHED …
    │   │   ├── PlayerRole.java           # BATSMAN, BOWLER, ALL_ROUNDER, WICKET_KEEPER
    │   │   └── WicketType.java           # BOWLED, CAUGHT, LBW, RUN_OUT …
    │   ├── models/
    │   │   ├── Ball.java                 # ballNumber, bowledBy, facedBy, runsScored
    │   │   ├── Innings.java              # addBall(), printPlayerStats()
    │   │   ├── Match.java                # processBall(), startNextInnings()
    │   │   ├── Player.java               # id, name, role, stats
    │   │   ├── PlayerStats.java          # updateRuns(), incrementBallsPlayed()
    │   │   ├── Team.java                 # id, name, players
    │   │   └── Wicket.java               # wicketType, playerOut, caughtBy, runoutBy
    │   ├── observers/
    │   │   ├── CommentaryDisplay.java    # MatchObserver · update()
    │   │   ├── MatchObserver.java        # update()
    │   │   ├── ScorecardDisplay.java     # MatchObserver · update()
    │   │   └── UserNotifier.java         # MatchObserver · update()
    │   ├── repositories/
    │   │   └── MatchRepository.java      # save(), findById()
    │   ├── states/
    │   │   ├── FinishedState.java        # MatchState · processBall()
    │   │   ├── InBreakState.java         # processBall(), startNextInnings()
    │   │   ├── LiveState.java            # processBall(), checkForMatchEnd()
    │   │   ├── MatchState.java           # processBall(), startNextInnings()
    │   │   └── ScheduledState.java       # MatchState · processBall()
    │   ├── strategy/
    │   │   ├── MatchFormatStrategy.java  # getTotalInnings(), getTotalOvers()
    │   │   ├── ODIFormatStrategy.java    # ODIFormatStrategy, TestFormatStrategy
    │   │   └── T20FormatStrategy.java    # Specializes MatchFormatStrategy
    │   ├── CommentaryManager.java        # generateCommentary()
    │   ├── CricinfoDemo.java             # Run the course scenarios
    │   └── CricInfoService.java          # createMatch(), startMatch()
    └── test/java/com/systemdesign/lld/cricinfo/
        └── CricketMatchTest.java         # Batting totals across deliveries
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `enums` | [ExtraType.java](./src/main/java/com/systemdesign/lld/cricinfo/enums/ExtraType.java) · [MatchStatus.java](./src/main/java/com/systemdesign/lld/cricinfo/enums/MatchStatus.java) · [PlayerRole.java](./src/main/java/com/systemdesign/lld/cricinfo/enums/PlayerRole.java) · [WicketType.java](./src/main/java/com/systemdesign/lld/cricinfo/enums/WicketType.java) |
| `models` | [Ball.java](./src/main/java/com/systemdesign/lld/cricinfo/models/Ball.java) · [Innings.java](./src/main/java/com/systemdesign/lld/cricinfo/models/Innings.java) · [Match.java](./src/main/java/com/systemdesign/lld/cricinfo/models/Match.java) · [Player.java](./src/main/java/com/systemdesign/lld/cricinfo/models/Player.java) · [PlayerStats.java](./src/main/java/com/systemdesign/lld/cricinfo/models/PlayerStats.java) · [Team.java](./src/main/java/com/systemdesign/lld/cricinfo/models/Team.java) · [Wicket.java](./src/main/java/com/systemdesign/lld/cricinfo/models/Wicket.java) |
| `observers` | [CommentaryDisplay.java](./src/main/java/com/systemdesign/lld/cricinfo/observers/CommentaryDisplay.java) · [MatchObserver.java](./src/main/java/com/systemdesign/lld/cricinfo/observers/MatchObserver.java) · [ScorecardDisplay.java](./src/main/java/com/systemdesign/lld/cricinfo/observers/ScorecardDisplay.java) · [UserNotifier.java](./src/main/java/com/systemdesign/lld/cricinfo/observers/UserNotifier.java) |
| `repositories` | [MatchRepository.java](./src/main/java/com/systemdesign/lld/cricinfo/repositories/MatchRepository.java) |
| `states` | [FinishedState.java](./src/main/java/com/systemdesign/lld/cricinfo/states/FinishedState.java) · [InBreakState.java](./src/main/java/com/systemdesign/lld/cricinfo/states/InBreakState.java) · [LiveState.java](./src/main/java/com/systemdesign/lld/cricinfo/states/LiveState.java) · [MatchState.java](./src/main/java/com/systemdesign/lld/cricinfo/states/MatchState.java) · [ScheduledState.java](./src/main/java/com/systemdesign/lld/cricinfo/states/ScheduledState.java) |
| `strategy` | [MatchFormatStrategy.java](./src/main/java/com/systemdesign/lld/cricinfo/strategy/MatchFormatStrategy.java) · [ODIFormatStrategy.java](./src/main/java/com/systemdesign/lld/cricinfo/strategy/ODIFormatStrategy.java) · [T20FormatStrategy.java](./src/main/java/com/systemdesign/lld/cricinfo/strategy/T20FormatStrategy.java) |
| Main | [CommentaryManager.java](./src/main/java/com/systemdesign/lld/cricinfo/CommentaryManager.java) · [CricinfoDemo.java](./src/main/java/com/systemdesign/lld/cricinfo/CricinfoDemo.java) · [CricInfoService.java](./src/main/java/com/systemdesign/lld/cricinfo/CricInfoService.java) |
| Local test | [CricketMatchTest.java](./src/test/java/com/systemdesign/lld/cricinfo/CricketMatchTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-cricinfo#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-cricinfo#5-run-and-test)

From this folder, run the local check for **batting totals across deliveries** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.cricinfo.CricketMatchTest
java -cp "$classes" com.systemdesign.lld.cricinfo.CricinfoDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Batting totals across deliveries

Match T20 created between India and Australia.
Match 4c46bc1f-6f44-48cc-9149-e911d3c0056d is now LIVE.

--- SIMULATING FIRST INNINGS ---

--- SCORECARD UPDATE ---
India: 2/0 (Overs: 0.1)
------------------------
[COMMENTARY]: Virat takes 2 runs.

--- SCORECARD UPDATE ---
India: 3/0 (Overs: 0.2)
------------------------
[COMMENTARY]: Virat takes 1 run.

--- SCORECARD UPDATE ---
India: 9/0 (Overs: 0.3)
------------------------
[COMMENTARY]: Six, Rohit clears the ropes.
[NOTIFICATION]: It's a boundary! 6 runs.

--- SCORECARD UPDATE ---
India: 9/1 (Overs: 0.4)
------------------------
[COMMENTARY]: Starc bowls Rohit, the stumps are hit.
[NOTIFICATION]: Wicket! A player is out.

--- SCORECARD UPDATE ---
India: 9/2 (Overs: 0.5)
------------------------
[COMMENTARY]: Bumrah given LBW off Starc.
[NOTIFICATION]: Wicket! A player is out.

--- SCORECARD UPDATE ---
India: 13/2 (Overs: 1.0)
------------------------
[COMMENTARY]: Four runs, Jadeja finds the boundary.
[NOTIFICATION]: It's a boundary! 4 runs.

--- SCORECARD UPDATE ---
India: 13/3 (Overs: 1.1)
------------------------
[COMMENTARY]: Jadeja caught off Starc.
[NOTIFICATION]: Wicket! A player is out.
End of the innings!

--- END OF INNINGS ---
Final Score: India: 13/3 (Overs: 1.1)
------------------------
[COMMENTARY]: Inning has ended!
[NOTIFICATION]: Inning has ended!


--- INNINGS BREAK ---
Players are off the field. Preparing for the second innings.
Starting the next innings...

--- SIMULATING SECOND INNINGS ---

--- SCORECARD UPDATE ---
Australia: 4/0 (Overs: 0.1)
------------------------
[COMMENTARY]: Four runs, Warner finds the boundary.
[NOTIFICATION]: It's a boundary! 4 runs.

--- SCORECARD UPDATE ---
Australia: 5/0 (Overs: 0.2)
------------------------
[COMMENTARY]: Warner takes 1 run.

--- SCORECARD UPDATE ---
Australia: 5/1 (Overs: 0.3)
------------------------
[COMMENTARY]: Bumrah bowls Warner, the stumps are hit.
[NOTIFICATION]: Wicket! A player is out.

--- SCORECARD UPDATE ---
Australia: 5/2 (Overs: 0.4)
------------------------
[COMMENTARY]: Starc given LBW off Bumrah.
[NOTIFICATION]: Wicket! A player is out.

--- SCORECARD UPDATE ---
Australia: 5/3 (Overs: 0.5)
------------------------
[COMMENTARY]: Maxwell stumped off Bumrah.
[NOTIFICATION]: Wicket! A player is out.
MATCH FINISHED!

--- MATCH RESULT ---
INDIA WON BY 8 RUNS
--------------------
Player Stats:
Inning 1
Player: Starc - Stats: Runs: 0, Balls Played: 0, Wickets: 3, Runs Conceded: 13, Balls Bowled: 7
Player: Bumrah - Stats: Runs: 0, Balls Played: 1, Wickets: 0, Runs Conceded: 0, Balls Bowled: 0
Player: Jadeja - Stats: Runs: 4, Balls Played: 2, Wickets: 0, Runs Conceded: 0, Balls Bowled: 0
Player: Rohit - Stats: Runs: 6, Balls Played: 2, Wickets: 0, Runs Conceded: 0, Balls Bowled: 0
Player: Virat - Stats: Runs: 3, Balls Played: 2, Wickets: 0, Runs Conceded: 0, Balls Bowled: 0
Inning 2
Player: Starc - Stats: Runs: 0, Balls Played: 1, Wickets: 0, Runs Conceded: 0, Balls Bowled: 0
Player: Bumrah - Stats: Runs: 0, Balls Played: 0, Wickets: 3, Runs Conceded: 5, Balls Bowled: 5
Player: Maxwell - Stats: Runs: 0, Balls Played: 1, Wickets: 0, Runs Conceded: 0, Balls Bowled: 0
Player: Warner - Stats: Runs: 5, Balls Played: 3, Wickets: 0, Runs Conceded: 0, Balls Bowled: 0
[COMMENTARY]: Match has finished!
[NOTIFICATION]: Match has finished!
Match 4c46bc1f-6f44-48cc-9149-e911d3c0056d has FINISHED.
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-cricinfo#6-concurrency-and-thread-safety)

Singleton initialization protects service creation. Each delivery changes the score, player statistics and match state. Publish commentary only after those values describe the same ball.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
public synchronized void addBall(Ball ball) {
    balls.add(ball);
    int runsScored = ball.getRunsScored();
    this.score += runsScored;
    if (ball.getExtraType() == ExtraType.WIDE || ball.getExtraType() == ExtraType.NO_BALL) {
        this.score += 1;
    }

    if (ball.isWicket()) {
        this.wickets++;
    }
}

public synchronized int getScore() { return score; }
public synchronized int getWickets() { return wickets; }
```

```java
private final List<MatchObserver> observers = new CopyOnWriteArrayList<>();

public void addObserver(MatchObserver observer) { observers.add(observer); }
public void removeObserver(MatchObserver observer) { observers.remove(observer); }

public void notifyObservers(Ball ball) {
    for (MatchObserver observer : observers) {
        observer.update(this, ball);
    }
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-cricinfo#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Multiple Concurrent Matches</summary>

```java
public List<Match> getLiveMatches() {
    return matchRepository.findAll().stream()
            .filter(m -> m.getCurrentStatus() == MatchStatus.LIVE)
            .collect(Collectors.toList());
}
```

</details>

<details>
<summary>Ball-by-Ball Commentary Feed</summary>

```java
public class CommentaryFeed implements MatchObserver {
    private final List<String> feed = new CopyOnWriteArrayList<>();

    @Override
    public void update(Match match, Ball lastBall) {
        if (lastBall == null) return;
        String line = lastBall.getCommentary();
        feed.add(line);
    }

    public List<String> getFeed() { return feed; }
}
```

</details>

<details>
<summary>Player Career Stats Aggregation</summary>

```java
public class CareerStatsService implements MatchObserver {
    private final Map<Player, PlayerStats> career = new ConcurrentHashMap<>();

    @Override
    public void update(Match match, Ball lastBall) {
        if (match.getCurrentStatus() != MatchStatus.FINISHED) return;
        for (Innings innings : match.getInnings()) {
            innings.getPlayerStats().forEach((player, stats) -> {
                PlayerStats c = career.computeIfAbsent(player, p -> new PlayerStats());
                c.updateRuns(stats.getRuns());
                c.addWickets(stats.getWickets());
            });
        }
    }

    public PlayerStats getCareerStats(Player player) { return career.get(player); }
}
```

</details>

<details>
<summary>Tournament and Points Table</summary>

```java
public class PointsTable implements MatchObserver {
    private final Map<Team, Integer> points = new ConcurrentHashMap<>();

    @Override
    public void update(Match match, Ball lastBall) {
        if (match.getCurrentStatus() != MatchStatus.FINISHED) return;
        Team winner = match.getWinner();
        if (winner == null) {
            points.merge(match.getTeam1(), 1, Integer::sum);
            points.merge(match.getTeam2(), 1, Integer::sum);
        } else {
            points.merge(winner, 2, Integer::sum);
        }
    }

    public Map<Team, Integer> getStandings() { return points; }
}
```

</details>
