# Design Chess Game

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Polymorphism`, `Move validation`, `King safety`

Each `Piece` implements its movement rules. `Board` supplies position and occupancy information. `Game` decides whether a proposed `Move` is legal for the current player and whether the game has ended.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.2 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-chess-game#3-2-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  A rook can move sideways geometrically. If it is shielding its king from an enemy rook, moving it sideways would expose check. Reject the move and preserve the original position.

**Trace the demo** · [ChessGameDemo](./src/main/java/com/systemdesign/lld/chess/ChessGameDemo.java)

The white queen captures the pawn on f7. Checkmate ends the game, so the next move fails before another entry can be added to history.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why does a piece need the board?** | A bishop’s diagonal may contain a blocker. Its source and destination alone cannot establish a clear path. |
| **How do check and checkmate differ?** | Check means the king is attacked. Checkmate also requires that every legal response fails, including a capture or a blocking move. |
| **What must undo restore?** | Restore the moved and captured pieces, side to move and game status. A timed game must also restore its clock state. A new move after undo invalidates the old redo path. |
| **How do timers interact with move notation?** | Record the source, destination and any promotion with the accepted move. Keep the clock snapshot alongside it so undo restores both the position and the time remaining. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class Color {
        <<enumeration>>
        WHITE
        BLACK
        +opposite() Color
    }

    class PieceType {
        <<enumeration>>
        KING
        QUEEN
        ROOK
        BISHOP
        KNIGHT
        PAWN
    }

    class GameStatus {
        <<enumeration>>
        ACTIVE
        CHECK
        CHECKMATE
        STALEMATE
        RESIGNED
    }

    class ChessException {
        +ChessException(String message)
    }

    class Player {
        -String name
        -Color color
    }

    class Position {
        -int row
        -int col
    }

    class Move {
        -Position source
        -Position destination
        -Piece piece
        -Piece capturedPiece
        -boolean isPromotion
    }

    class Piece {
        <<abstract>>
        -Color color
        -PieceType pieceType
        -boolean hasMoved
        +canMove(Board board, Position from, Position to) boolean
    }

    class King {
        +canMove(Board board, Position from, Position to) boolean
    }

    class Queen {
        +canMove(Board board, Position from, Position to) boolean
    }

    class Rook {
        +canMove(Board board, Position from, Position to) boolean
    }

    class Bishop {
        +canMove(Board board, Position from, Position to) boolean
    }

    class Knight {
        +canMove(Board board, Position from, Position to) boolean
    }

    class Pawn {
        +canMove(Board board, Position from, Position to) boolean
    }

    class Board {
        -Piece[8][8] grid
        +movePiece(Position from, Position to)
        +findKing(Color color) Position
    }

    class Game {
        -Board board
        -Player[2] players
        -Color currentTurn
        -List~Move~ moveHistory
        -GameStatus status
        +makeMove(Position from, Position to) boolean
        +isInCheck(Color color) boolean
        +isCheckmate(Color color) boolean
        +resign(Color color)
    }

    Piece --> Color : has
    Piece --> PieceType : has
    Piece <|-- King
    Piece <|-- Queen
    Piece <|-- Rook
    Piece <|-- Bishop
    Piece <|-- Knight
    Piece <|-- Pawn
    Player --> Color : plays as
    Move --> Position : source + destination
    Move --> Piece : moved piece
    Board *-- Piece : contains
    Game *-- Board : manages
    Game --> Player : has
    Game --> GameStatus : tracks
    Game --> Move : records
    Game --> ChessException : throws
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Check a sliding path | $O(N)$ | $O(1)$ | At most N squares on an N by N board. |
| Inspect all source and target pairs | $O(N^4)$ | $O(1)$ | Candidate enumeration only. Each candidate still needs legality checks. |
| Store the board | $O(N^2)$ | $O(N^2)$ | The chessboard fixes N at eight. |

---

## Project Layout

```text
design-chess-game/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/chess/
    │   ├── enums/
    │   │   ├── Color.java       # WHITE, BLACK
    │   │   ├── GameStatus.java  # ACTIVE, CHECK, CHECKMATE, STALEMATE …
    │   │   └── PieceType.java   # KING, QUEEN, ROOK, BISHOP …
    │   ├── models/
    │   │   ├── Move.java        # source, destination, piece, capturedPiece
    │   │   ├── Player.java      # name, color
    │   │   └── Position.java    # row, col, p, file
    │   ├── pieces/
    │   │   ├── Bishop.java      # Piece · canMove()
    │   │   ├── King.java        # Piece · canMove(), canCastle()
    │   │   ├── Knight.java      # Piece · canMove()
    │   │   ├── Pawn.java        # Piece · canMove()
    │   │   ├── Piece.java       # canMove(), hasMoved()
    │   │   ├── Queen.java       # Piece · canMove()
    │   │   └── Rook.java        # Piece · canMove()
    │   ├── Board.java           # initialize(), movePiece()
    │   ├── ChessException.java  # Illegal moves and game state errors
    │   ├── ChessGameDemo.java   # Run the course scenarios
    │   └── Game.java            # makeMove(), executeCastlingRookMove()
    └── test/java/com/systemdesign/lld/chess/
        └── ChessGameTest.java   # Turn enforcement and move history
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `enums` | [Color.java](./src/main/java/com/systemdesign/lld/chess/enums/Color.java) · [GameStatus.java](./src/main/java/com/systemdesign/lld/chess/enums/GameStatus.java) · [PieceType.java](./src/main/java/com/systemdesign/lld/chess/enums/PieceType.java) |
| `models` | [Move.java](./src/main/java/com/systemdesign/lld/chess/models/Move.java) · [Player.java](./src/main/java/com/systemdesign/lld/chess/models/Player.java) · [Position.java](./src/main/java/com/systemdesign/lld/chess/models/Position.java) |
| `pieces` | [Bishop.java](./src/main/java/com/systemdesign/lld/chess/pieces/Bishop.java) · [King.java](./src/main/java/com/systemdesign/lld/chess/pieces/King.java) · [Knight.java](./src/main/java/com/systemdesign/lld/chess/pieces/Knight.java) · [Pawn.java](./src/main/java/com/systemdesign/lld/chess/pieces/Pawn.java) · [Piece.java](./src/main/java/com/systemdesign/lld/chess/pieces/Piece.java) · [Queen.java](./src/main/java/com/systemdesign/lld/chess/pieces/Queen.java) · [Rook.java](./src/main/java/com/systemdesign/lld/chess/pieces/Rook.java) |
| Main | [Board.java](./src/main/java/com/systemdesign/lld/chess/Board.java) · [ChessException.java](./src/main/java/com/systemdesign/lld/chess/ChessException.java) · [ChessGameDemo.java](./src/main/java/com/systemdesign/lld/chess/ChessGameDemo.java) · [Game.java](./src/main/java/com/systemdesign/lld/chess/Game.java) |
| Local test | [ChessGameTest.java](./src/test/java/com/systemdesign/lld/chess/ChessGameTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-chess-game#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-chess-game#5-run-and-test)

From this folder, run the local check for **turn enforcement and move history** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.chess.ChessGameTest
java -cp "$classes" com.systemdesign.lld.chess.ChessGameDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Turn enforcement and move history

========== CHESS GAME: Alice (White) vs Bob (Black) ==========

--- Move 1: White Pawn e2 -> e4 ---
Status: ACTIVE

--- Move 2: Black Pawn e7 -> e5 ---
Status: ACTIVE

--- Move 3: White Bishop f1 -> c4 ---
Status: ACTIVE

--- Move 4: Black Knight b8 -> c6 ---
Status: ACTIVE

--- Move 5: White Queen d1 -> h5 ---
Status: ACTIVE

--- Move 6: Black Knight g8 -> f6 ---
Status: ACTIVE

--- Move 7: White Queen h5 -> f7 (Scholar's Mate!) ---
Status: CHECKMATE

Game Over! Final status: CHECKMATE
Move history (7 moves):
  WHITE PAWN e2 -> e4
  BLACK PAWN e7 -> e5
  WHITE BISHOP f1 -> c4
  BLACK KNIGHT b8 -> c6
  WHITE QUEEN d1 -> h5
  BLACK KNIGHT g8 -> f6
  WHITE QUEEN h5 -> f7 captures PAWN

--- Attempt move after checkmate ---
Caught: Game is already over: CHECKMATE
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-chess-game#6-concurrency-and-thread-safety)

Validate and apply a move against the same board position. If the board changes between checking king safety and updating history, a previously legal move can expose the king.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
public synchronized boolean makeMove(Position from, Position to) {

}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-chess-game#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Undo/Redo Moves</summary>

```java
private final Stack<Move> undoStack = new Stack<>();

public void undoLastMove() {
    if (moveHistory.isEmpty()) {
        throw new ChessException("No moves to undo");
    }
    Move lastMove = moveHistory.remove(moveHistory.size() - 1);

    board.setPiece(lastMove.getSource(), lastMove.getPiece());
    board.setPiece(lastMove.getDestination(), lastMove.getCapturedPiece());
    lastMove.getPiece().setHasMoved(false);

    if (lastMove.isPromotion()) {
        board.setPiece(lastMove.getSource(), lastMove.getPiece());
    }

    undoStack.push(lastMove);
    currentTurn = currentTurn.opposite();
    updateGameStatus();
}

public void redo() {
    if (undoStack.isEmpty()) {
        throw new ChessException("No moves to redo");
    }
    Move move = undoStack.pop();
    makeMove(move.getSource(), move.getDestination());
}
```

</details>

<details>
<summary>Move Timer/Clock</summary>

```java
class ChessClock {
    private long whiteTimeMillis;
    private long blackTimeMillis;
    private long lastMoveTimestamp;
    private Color activeColor;

    public ChessClock(long timePerPlayerMillis) {
        this.whiteTimeMillis = timePerPlayerMillis;
        this.blackTimeMillis = timePerPlayerMillis;
    }

    public void startTurn(Color color) {
        this.activeColor = color;
        this.lastMoveTimestamp = System.currentTimeMillis();
    }

    public void endTurn() {
        long elapsed = System.currentTimeMillis() - lastMoveTimestamp;
        if (activeColor == Color.WHITE) {
            whiteTimeMillis -= elapsed;
        } else {
            blackTimeMillis -= elapsed;
        }
    }

    public boolean isTimeUp(Color color) {
        return (color == Color.WHITE ? whiteTimeMillis : blackTimeMillis) <= 0;
    }

    public long getRemainingTime(Color color) {
        return color == Color.WHITE ? whiteTimeMillis : blackTimeMillis;
    }
}
```

</details>

<details>
<summary>Move Notation</summary>

```java
class MoveNotation {
    public static String toAlgebraic(Move move) {
        Piece piece = move.getPiece();
        String pieceSymbol = getPieceSymbol(piece.getPieceType());
        String destination = move.getDestination().toString();
        String capture = move.getCapturedPiece() != null ? "x" : "";

        if (piece.getPieceType() == PieceType.KING
                && Math.abs(move.getDestination().getCol()
                    - move.getSource().getCol()) == 2) {
            return move.getDestination().getCol() > move.getSource().getCol()
                ? "O-O" : "O-O-O";
        }

        if (piece.getPieceType() == PieceType.PAWN) {
            if (capture.isEmpty()) return destination;
            return move.getSource().toString().charAt(0) + capture + destination;
        }

        return pieceSymbol + capture + destination;
    }

    private static String getPieceSymbol(PieceType type) {
        return switch (type) {
            case KING -> "K";
            case QUEEN -> "Q";
            case ROOK -> "R";
            case BISHOP -> "B";
            case KNIGHT -> "N";
            default -> "";
        };
    }
}
```

</details>
