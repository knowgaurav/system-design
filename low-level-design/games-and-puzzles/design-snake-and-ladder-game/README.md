# Design Snake and Ladder Game

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Board mapping, injected die

Rotate through a list of players and return a record of each roll, starting square and destination.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class SnakeAndLadderDemo {
        +main()
    }
    class GameBuilder {
        +size()
        +dice()
        +placement()
        +shuffled()
    }
    class Board {
        +advance()
        +of()
    }
    class Game {
        +play()
        +winner()
        +status()
    }
    class Snake
    class Ladder
    class Turn
    class Dice {
        +getAsInt()
    }
    SnakeAndLadderDemo ..> GameBuilder
    SnakeAndLadderDemo ..> Board
    SnakeAndLadderDemo ..> Snake
    SnakeAndLadderDemo ..> Ladder
    GameBuilder ..> Board
    GameBuilder ..> Game
    GameBuilder ..> Dice
    Game ..> Board
    Game ..> Turn
```

### Rules and scope

Players must land exactly on the final square. Overshoots consume a turn. A roll applies at most one snake or ladder, so a cycle in the board cannot trap a player.

## Complexity and Trade-offs

A turn rolls D dice in O(D) time and looks up a jump in expected O(1) time. Storage scales with the number of players and jumps. Supply an IntSupplier for reproducible rolls.

## Extensions

Multiple dice, board builder, replaceable jump placement.

Shuffling all interior squares takes O(N) memory but guarantees that random placement terminates even on a crowded board. Each turn costs O(D) for D dice.

## Concurrency and Thread Safety

A single turn includes rolling, jumping, checking the winner and advancing the player. Board configuration is immutable during play.

## Test Coverage

- **Behavior**  [`exactFinish`](./src/test/java/com/systemdesign/lld/snakeandladder/SnakeAndLadderTest.java), [`invalidJump`](./src/test/java/com/systemdesign/lld/snakeandladder/SnakeAndLadderTest.java), [`oneJumpPerRoll`](./src/test/java/com/systemdesign/lld/snakeandladder/SnakeAndLadderTest.java), [`multipleDice`](./src/test/java/com/systemdesign/lld/snakeandladder/SnakeAndLadderTest.java), [`boundedPlacement`](./src/test/java/com/systemdesign/lld/snakeandladder/SnakeAndLadderTest.java)
- **Concurrency**  [`parallelTurns`](./src/main/java/com/systemdesign/lld/snakeandladder/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`Game.java`](./src/main/java/com/systemdesign/lld/snakeandladder/Game.java)
- [`SnakeAndLadderDemo.java`](./src/main/java/com/systemdesign/lld/snakeandladder/SnakeAndLadderDemo.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/snakeandladder/concurrency/ConcurrencyDemo.java)

**entities**

- [`Board.java`](./src/main/java/com/systemdesign/lld/snakeandladder/entities/Board.java)
- [`BoardEntity.java`](./src/main/java/com/systemdesign/lld/snakeandladder/entities/BoardEntity.java)
- [`Dice.java`](./src/main/java/com/systemdesign/lld/snakeandladder/entities/Dice.java)
- [`Ladder.java`](./src/main/java/com/systemdesign/lld/snakeandladder/entities/Ladder.java)
- [`Player.java`](./src/main/java/com/systemdesign/lld/snakeandladder/entities/Player.java)
- [`Snake.java`](./src/main/java/com/systemdesign/lld/snakeandladder/entities/Snake.java)

**enums**

- [`GameStatus.java`](./src/main/java/com/systemdesign/lld/snakeandladder/enums/GameStatus.java)

**extensions**

- [`GameBuilder.java`](./src/main/java/com/systemdesign/lld/snakeandladder/extensions/GameBuilder.java)
- [`Placement.java`](./src/main/java/com/systemdesign/lld/snakeandladder/extensions/Placement.java)
- [`Turn.java`](./src/main/java/com/systemdesign/lld/snakeandladder/extensions/Turn.java)

**tests**

- [`SnakeAndLadderTest.java`](./src/test/java/com/systemdesign/lld/snakeandladder/SnakeAndLadderTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.snakeandladder.SnakeAndLadderTest
java -cp out com.systemdesign.lld.snakeandladder.SnakeAndLadderDemo
java -cp out com.systemdesign.lld.snakeandladder.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] exactFinish
  [PASS] invalidJump
  [PASS] oneJumpPerRoll
  [PASS] multipleDice
  [PASS] boundedPlacement
  [PASS] parallelTurns
Results: 6 passed, 0 failed
Turn[player=Rae, from=0, roll=3, to=3]
Turn[player=Jay, from=0, roll=8, to=8]
Turn[player=Rae, from=3, roll=8, to=11]
Turn[player=Jay, from=8, roll=7, to=15]
12
Verified parallelTurns
```
