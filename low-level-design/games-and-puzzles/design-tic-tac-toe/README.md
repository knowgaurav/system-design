# Design Tic Tac Toe

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Signed counters, turn validation

Play on an N × N board. Each move updates the row, column and any diagonals that cross the chosen cell.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class TicTacToeDemo {
        +main()
    }
    class Game {
        +move()
        +computer()
        +rematch()
        +wins()
    }
    class Board {
        +turn()
        +play()
        +winner()
        +finished()
    }
    class Symbol
    class Opponent
    class Player
    class InvalidMoveException
    class Cell
    TicTacToeDemo ..> Game
    TicTacToeDemo ..> Symbol
    Game ..> Board
    Game ..> Symbol
    Game ..> Opponent
    Game ..> Player
    Game ..> Cell
    Board ..> Symbol
    Board ..> InvalidMoveException
    Opponent ..> Board
    Opponent ..> Symbol
    Opponent ..> Cell
    Player ..> Symbol
    Player ..> InvalidMoveException
```

### Rules and scope

A mark contributes +1 for X and −1 for O. A line wins when its absolute sum reaches N. Invalid moves leave the turn unchanged.

## Complexity and Trade-offs

A move costs O(1). The board needs O(N²) space to reject occupied squares. The counters only support wins spanning a complete line.

## Extensions

Configurable boards, tactical computer player, match scores.

A tactical player checks immediate wins and blocks in O(N³) time. The first free square breaks ties. It does not search the full game tree.

## Concurrency and Thread Safety

The match owns the board. Checking a player's identity and applying a move share one monitor, so two requests for the same turn cannot both succeed.

## Test Coverage

- **Behavior**  [`diagonalWin`](./src/test/java/com/systemdesign/lld/tictactoe/TicTacToeTest.java), [`invalidMovesPreserveTurn`](./src/test/java/com/systemdesign/lld/tictactoe/TicTacToeTest.java), [`draw`](./src/test/java/com/systemdesign/lld/tictactoe/TicTacToeTest.java), [`secondPlayerWins`](./src/test/java/com/systemdesign/lld/tictactoe/TicTacToeTest.java), [`blocksThreat`](./src/test/java/com/systemdesign/lld/tictactoe/TicTacToeTest.java), [`keepsScore`](./src/test/java/com/systemdesign/lld/tictactoe/TicTacToeTest.java)
- **Concurrency**  [`oneMovePerTurn`](./src/main/java/com/systemdesign/lld/tictactoe/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`TicTacToeDemo.java`](./src/main/java/com/systemdesign/lld/tictactoe/TicTacToeDemo.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/tictactoe/concurrency/ConcurrencyDemo.java)

**entities**

- [`Board.java`](./src/main/java/com/systemdesign/lld/tictactoe/entities/Board.java)
- [`Cell.java`](./src/main/java/com/systemdesign/lld/tictactoe/entities/Cell.java)
- [`Game.java`](./src/main/java/com/systemdesign/lld/tictactoe/entities/Game.java)
- [`Player.java`](./src/main/java/com/systemdesign/lld/tictactoe/entities/Player.java)

**enums**

- [`GameStatus.java`](./src/main/java/com/systemdesign/lld/tictactoe/enums/GameStatus.java)
- [`Symbol.java`](./src/main/java/com/systemdesign/lld/tictactoe/enums/Symbol.java)

**exceptions**

- [`InvalidMoveException.java`](./src/main/java/com/systemdesign/lld/tictactoe/exceptions/InvalidMoveException.java)

**extensions**

- [`Opponent.java`](./src/main/java/com/systemdesign/lld/tictactoe/extensions/Opponent.java)

**tests**

- [`TicTacToeTest.java`](./src/test/java/com/systemdesign/lld/tictactoe/TicTacToeTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.tictactoe.TicTacToeTest
java -cp out com.systemdesign.lld.tictactoe.TicTacToeDemo
java -cp out com.systemdesign.lld.tictactoe.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] diagonalWin
  [PASS] invalidMovesPreserveTurn
  [PASS] draw
  [PASS] secondPlayerWins
  [PASS] blocksThreat
  [PASS] keepsScore
  [PASS] oneMovePerTurn
Results: 7 passed, 0 failed
X wins after round one = 1
Score after reset = 1
PLAYING
Verified oneMovePerTurn
```
