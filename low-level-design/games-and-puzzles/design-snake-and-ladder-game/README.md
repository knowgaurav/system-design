# Design Snake and Ladder Game

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Builder`, `Turn rotation`, `Jump lookup`

`Game` coordinates `Dice`, `Player` and `Board`. `Snake` and `Ladder` share the `BoardEntity` abstraction. `GameBuilder` assembles a valid starting configuration before play begins.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-snake-and-ladder#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  A player on square 6 rolls 3. If a ladder starts on 9 and ends on 24, the stored position becomes 24. Check the finishing rule against the resolved square.

**Trace the demo** · [SnakeAndLadderDemo](./src/main/java/com/systemdesign/lld/snakeandladder/SnakeAndLadderDemo.java)

Follow one six from the dice roll to the resulting square. Resolve a snake or ladder before deciding whose turn comes next. A six gives the same player another turn.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why a map for the board?** | A jump is keyed by its starting square. Landing on an ordinary square requires only a failed lookup, and empty squares need no entries. |
| **Where does a second die change the design?** | `Dice` combines the rolls. `Board` still receives one candidate position, so snake and ladder lookup stays independent of the dice count. |
| **Which actions form one turn?** | Identify the player, roll, resolve the destination, update the position and either finish or rotate the turn. Interleaving two rolls could move the same player twice. |
| **What can go wrong with random placement?** | Two jumps can claim the same starting square. Select distinct starts from the available interior squares and reject a layout that needs more starts than the board offers. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class GameStatus {
        <<enumeration>>
        NOT_STARTED
        RUNNING
        FINISHED
    }

    class BoardEntity {
        <<abstract>>
        -int start
        -int end
    }

    class Snake {
        +Snake(int start, int end)
    }

    class Ladder {
        +Ladder(int start, int end)
    }

    class Player {
        -String name
        -int position
    }

    class Dice {
        -int minValue
        -int maxValue
        +roll() int
    }

    class Board {
        -int size
        -Map~Integer,Integer~ snakesAndLadders
        +getFinalPosition(int) int
    }

    class Game {
        -Board board
        -Queue~Player~ players
        -Dice dice
        -GameStatus status
        -Player winner
        +play()
        -takeTurn(Player)
    }

    class GameBuilder {
        -Board board
        -Queue~Player~ players
        -Dice dice
        +setBoard(int, List) Builder
        +setPlayers(List) Builder
        +setDice(Dice) Builder
        +build() Game
    }

    BoardEntity <|-- Snake
    BoardEntity <|-- Ladder
    Board o-- BoardEntity
    Game *-- Board
    Game *-- Dice
    Game o-- Player
    Game --> GameStatus
    Game ..> GameBuilder : created by
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Resolve a landing | $O(1)$ | $O(1)$ | Expected map lookup for a single jump. |
| Play a turn | $O(D)$ | $O(1)$ | D dice, one lookup and one turn change. |
| Store the game | $O(P + J)$ | $O(P + J)$ | P players and J jumps. |

---

## Project Layout

```text
design-snake-and-ladder-game/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/snakeandladder/
    │   ├── entities/
    │   │   ├── Board.java           # size, snakesAndLadders, start, end
    │   │   ├── BoardEntity.java     # Start and destination squares
    │   │   ├── Dice.java            # roll()
    │   │   ├── Ladder.java          # Advance to a higher square
    │   │   ├── Player.java          # name, position
    │   │   └── Snake.java           # Move back to a lower square
    │   ├── enums/
    │   │   └── GameStatus.java      # NOT_STARTED, RUNNING, FINISHED
    │   ├── Game.java                # play(), takeTurn()
    │   └── SnakeAndLadderDemo.java  # Run the course scenarios
    └── test/java/com/systemdesign/lld/snakeandladder/
        └── SnakeAndLadderTest.java  # Single jump and plain square
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `entities` | [Board.java](./src/main/java/com/systemdesign/lld/snakeandladder/entities/Board.java) · [BoardEntity.java](./src/main/java/com/systemdesign/lld/snakeandladder/entities/BoardEntity.java) · [Dice.java](./src/main/java/com/systemdesign/lld/snakeandladder/entities/Dice.java) · [Ladder.java](./src/main/java/com/systemdesign/lld/snakeandladder/entities/Ladder.java) · [Player.java](./src/main/java/com/systemdesign/lld/snakeandladder/entities/Player.java) · [Snake.java](./src/main/java/com/systemdesign/lld/snakeandladder/entities/Snake.java) |
| `enums` | [GameStatus.java](./src/main/java/com/systemdesign/lld/snakeandladder/enums/GameStatus.java) |
| Main | [Game.java](./src/main/java/com/systemdesign/lld/snakeandladder/Game.java) · [SnakeAndLadderDemo.java](./src/main/java/com/systemdesign/lld/snakeandladder/SnakeAndLadderDemo.java) |
| Local test | [SnakeAndLadderTest.java](./src/test/java/com/systemdesign/lld/snakeandladder/SnakeAndLadderTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-snake-and-ladder#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-snake-and-ladder#5-run-and-test)

The diagram labels the builder `GameBuilder`. In Java it is the nested `Game.Builder`.

From this folder, run the local check for **single jump and plain square** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.snakeandladder.SnakeAndLadderTest
java -cp "$classes" com.systemdesign.lld.snakeandladder.SnakeAndLadderDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Single jump and plain square

Game started!

Alice's turn. Rolled a 1.
Alice moved from 0 to 1.

Bob's turn. Rolled a 4.
Bob moved from 0 to 4.

Charlie's turn. Rolled a 2.
Charlie moved from 0 to 2.

Alice's turn. Rolled a 6.
Alice moved from 1 to 7.
Alice rolled a 6 and gets another turn!

Alice's turn. Rolled a 5.
Alice moved from 7 to 12.

Bob's turn. Rolled a 5.
Bob moved from 4 to 9.

Charlie's turn. Rolled a 6.
Charlie moved from 2 to 8.
Charlie rolled a 6 and gets another turn!

Charlie's turn. Rolled a 4.
Charlie moved from 8 to 12.

Alice's turn. Rolled a 6.
Alice moved from 12 to 18.
Alice rolled a 6 and gets another turn!

Alice's turn. Rolled a 2.
Alice moved from 18 to 20.

Bob's turn. Rolled a 5.
Bob moved from 9 to 14.

Charlie's turn. Rolled a 1.
Charlie moved from 12 to 13.

Alice's turn. Rolled a 3.
Alice moved from 20 to 23.

Bob's turn. Rolled a 2.
Bob moved from 14 to 16.

Charlie's turn. Rolled a 3.
Charlie moved from 13 to 16.

Alice's turn. Rolled a 1.
Wow! Alice found a ladder at 24 and climbed to 33.

Bob's turn. Rolled a 6.
Bob moved from 16 to 22.
Bob rolled a 6 and gets another turn!

Bob's turn. Rolled a 5.
Bob moved from 22 to 27.

Charlie's turn. Rolled a 1.
Oh no! Charlie was bitten by a snake at 17 and slid down to 7.

Alice's turn. Rolled a 1.
Alice moved from 33 to 34.

Bob's turn. Rolled a 3.
Bob moved from 27 to 30.

Charlie's turn. Rolled a 4.
Charlie moved from 7 to 11.

Alice's turn. Rolled a 3.
Alice moved from 34 to 37.

Bob's turn. Rolled a 3.
Bob moved from 30 to 33.

Charlie's turn. Rolled a 4.
Charlie moved from 11 to 15.

Alice's turn. Rolled a 6.
Alice moved from 37 to 43.
Alice rolled a 6 and gets another turn!

Alice's turn. Rolled a 3.
Alice moved from 43 to 46.

Bob's turn. Rolled a 2.
Bob moved from 33 to 35.

Charlie's turn. Rolled a 4.
Charlie moved from 15 to 19.

Alice's turn. Rolled a 2.
Alice moved from 46 to 48.

Bob's turn. Rolled a 1.
Bob moved from 35 to 36.

Charlie's turn. Rolled a 1.
Charlie moved from 19 to 20.

Alice's turn. Rolled a 6.
Oh no! Alice was bitten by a snake at 54 and slid down to 34.
Alice rolled a 6 and gets another turn!

Alice's turn. Rolled a 6.
Alice moved from 34 to 40.
Alice rolled a 6 and gets another turn!

Alice's turn. Rolled a 1.
Alice moved from 40 to 41.

Bob's turn. Rolled a 3.
Bob moved from 36 to 39.

Charlie's turn. Rolled a 4.
Wow! Charlie found a ladder at 24 and climbed to 33.

Alice's turn. Rolled a 1.
Wow! Alice found a ladder at 42 and climbed to 93.

Bob's turn. Rolled a 3.
Wow! Bob found a ladder at 42 and climbed to 93.

Charlie's turn. Rolled a 4.
Charlie moved from 33 to 37.

Alice's turn. Rolled a 5.
Oh no! Alice was bitten by a snake at 98 and slid down to 79.

Bob's turn. Rolled a 1.
Bob moved from 93 to 94.

Charlie's turn. Rolled a 3.
Charlie moved from 37 to 40.

Alice's turn. Rolled a 5.
Alice moved from 79 to 84.

Bob's turn. Rolled a 3.
Bob moved from 94 to 97.

Charlie's turn. Rolled a 2.
Wow! Charlie found a ladder at 42 and climbed to 93.

Alice's turn. Rolled a 4.
Alice moved from 84 to 88.

Bob's turn. Rolled a 3.
Hooray! Bob reached the final square 100 and won!
Game Finished!
The winner is Bob!
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-snake-and-ladder#6-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Configurable Dice Count</summary>

```java
public class DiceRoller {
    private final List<Dice> dice;

    public DiceRoller(List<Dice> dice) {
        this.dice = dice;
    }

    public RollResult rollAll() {
        int total = 0;
        Set<Integer> distinct = new HashSet<>();
        for (Dice die : dice) {
            int value = die.roll();
            total += value;
            distinct.add(value);
        }
        boolean isDouble = dice.size() > 1 && distinct.size() == 1;
        return new RollResult(total, isDouble);
    }
}
```

</details>

<details>
<summary>Configurable Board Size and Placement Strategy</summary>

```java
public interface BoardSetupStrategy {
    List<BoardEntity> generateEntities(int size);
}

public class RandomBoardSetupStrategy implements BoardSetupStrategy {
    private final int snakeCount;
    private final int ladderCount;

    public RandomBoardSetupStrategy(int snakeCount, int ladderCount) {
        this.snakeCount = snakeCount;
        this.ladderCount = ladderCount;
    }

    @Override
    public List<BoardEntity> generateEntities(int size) {
        List<BoardEntity> entities = new ArrayList<>();
        Random random = new Random();
        for (int i = 0; i < ladderCount; i++) {
            int start = random.nextInt(2, size - 1);
            int end = random.nextInt(start + 1, size);
            entities.add(new Ladder(start, end));
        }
        for (int i = 0; i < snakeCount; i++) {
            int start = random.nextInt(2, size);
            int end = random.nextInt(1, start);
            entities.add(new Snake(start, end));
        }
        return entities;
    }
}
```

</details>
