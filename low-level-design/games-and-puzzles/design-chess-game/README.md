# Design Chess Game

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Move simulation, attack detection

Move pieces using algebraic square names. The game handles castling, promotion, en passant, check, checkmate and stalemate.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class ChessGameDemo {
        +main()
    }
    class ChessSession {
        +remaining()
        +play()
        +undo()
        +redo()
    }
    class Game {
        +pieceAt()
        +move()
        +status()
        +copy()
    }
    class Board {
        +attacks()
    }
    class Piece
    class Rook {
        +type()
        +reaches()
    }
    class Queen {
        +type()
        +reaches()
    }
    class Pawn {
        +type()
        +reaches()
    }
    ChessGameDemo ..> ChessSession
    ChessSession ..> Game
    Game ..> Board
    Board ..> Piece
    Piece ..> Rook
    Piece ..> Queen
    Piece ..> Pawn
    Rook ..|> Piece
    Queen ..|> Piece
    Pawn ..|> Piece
```

### Rules and scope

The engine tries each move on a copy, then rejects positions that leave the moving king attacked. Promotion defaults to a queen. Repetition, material and move-count draws are outside this model.

## Complexity and Trade-offs

Copying 64 squares simplifies rollback. A terminal status check may try 64 × 64 pairs, so this design favors rule clarity over search speed.

## Extensions

Isolated games, undo and redo, chess clock, coordinate notation.

Snapshots restore castling rights, en passant and the clock together. Each move stores a 64-square board. The move list uses long coordinate notation with an optional promotion suffix.

## Concurrency and Thread Safety

Each session serializes clock accounting, move validation and history updates. No static board state is shared between games.

## Test Coverage

- **Behavior**  [`foolsMate`](./src/test/java/com/systemdesign/lld/chess/ChessGameTest.java), [`castling`](./src/test/java/com/systemdesign/lld/chess/ChessGameTest.java), [`enPassant`](./src/test/java/com/systemdesign/lld/chess/ChessGameTest.java), [`underpromotion`](./src/test/java/com/systemdesign/lld/chess/ChessGameTest.java), [`branchAndClock`](./src/test/java/com/systemdesign/lld/chess/ChessGameTest.java), [`undoEnPassant`](./src/test/java/com/systemdesign/lld/chess/ChessGameTest.java)
- **Concurrency**  [`parallelSessions`](./src/main/java/com/systemdesign/lld/chess/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`Board.java`](./src/main/java/com/systemdesign/lld/chess/Board.java)
- [`ChessException.java`](./src/main/java/com/systemdesign/lld/chess/ChessException.java)
- [`ChessGameDemo.java`](./src/main/java/com/systemdesign/lld/chess/ChessGameDemo.java)
- [`Game.java`](./src/main/java/com/systemdesign/lld/chess/Game.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/chess/concurrency/ConcurrencyDemo.java)

**enums**

- [`Color.java`](./src/main/java/com/systemdesign/lld/chess/enums/Color.java)
- [`GameStatus.java`](./src/main/java/com/systemdesign/lld/chess/enums/GameStatus.java)
- [`PieceType.java`](./src/main/java/com/systemdesign/lld/chess/enums/PieceType.java)

**extensions**

- [`ChessSession.java`](./src/main/java/com/systemdesign/lld/chess/extensions/ChessSession.java)
- [`TimeControl.java`](./src/main/java/com/systemdesign/lld/chess/extensions/TimeControl.java)

**models**

- [`Move.java`](./src/main/java/com/systemdesign/lld/chess/models/Move.java)
- [`Player.java`](./src/main/java/com/systemdesign/lld/chess/models/Player.java)
- [`Position.java`](./src/main/java/com/systemdesign/lld/chess/models/Position.java)

**pieces**

- [`Bishop.java`](./src/main/java/com/systemdesign/lld/chess/pieces/Bishop.java)
- [`King.java`](./src/main/java/com/systemdesign/lld/chess/pieces/King.java)
- [`Knight.java`](./src/main/java/com/systemdesign/lld/chess/pieces/Knight.java)
- [`Pawn.java`](./src/main/java/com/systemdesign/lld/chess/pieces/Pawn.java)
- [`Piece.java`](./src/main/java/com/systemdesign/lld/chess/pieces/Piece.java)
- [`Queen.java`](./src/main/java/com/systemdesign/lld/chess/pieces/Queen.java)
- [`Rook.java`](./src/main/java/com/systemdesign/lld/chess/pieces/Rook.java)

**tests**

- [`ChessGameTest.java`](./src/test/java/com/systemdesign/lld/chess/ChessGameTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.chess.ChessGameTest
java -cp out com.systemdesign.lld.chess.ChessGameDemo
java -cp out com.systemdesign.lld.chess.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] foolsMate
  [PASS] castling
  [PASS] enPassant
  [PASS] underpromotion
  [PASS] branchAndClock
  [PASS] undoEnPassant
  [PASS] parallelSessions
Results: 7 passed, 0 failed
After undo = e2e4
After redo = c7c5
Verified parallelSessions
```
