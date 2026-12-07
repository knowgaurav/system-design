# Design Tic Tac Toe

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Turn order`, `Board validation`, `Win detection`

`Game` owns the turn and outcome. `Board` holds the grid of `Cell` objects, and each `Player` has a `Symbol`. A move must satisfy both the rules of the game and the rules of the square.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.2 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-tic-tac-toe#3-2-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  X fills the last free cell and completes a diagonal. Check for a win before declaring a full board a draw.

**Trace the demo** · [TicTacToeDemo](./src/main/java/com/systemdesign/lld/tictactoe/TicTacToeDemo.java)

Alice completes the top row. `makeMove` returns immediately on a win. On a non-winning move, scanning for a full board can cost $O(N^2)$ even though checking the winning lines costs $O(N)$.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why separate Game and Board?** | `Board` can check occupancy and place a symbol. `Game` decides whether play is still allowed, who moves and whether to end the round. |
| **How do you check a win on an N by N board?** | Inspect the changed row and column, plus each diagonal containing the move. Every other line is unchanged. |
| **What if two moves arrive together?** | Serialize validation, placement, outcome and turn change per game. The demo accepts only coordinates, so it uses the current player when the lock is acquired. It cannot verify the caller’s identity. |
| **How would a scoreboard survive a rematch?** | Reset the grid and turn state for each round. Update the running score only when the round first reaches a terminal result, whether a human or an AI made the last move. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class Symbol {
        <<enumeration>>
        X
        O
        EMPTY
    }

    class GameStatus {
        <<enumeration>>
        IN_PROGRESS
        WINNER_X
        WINNER_O
        DRAW
    }

    class Cell {
        -Symbol symbol
        +isEmpty() boolean
    }

    class Player {
        -String name
        -Symbol symbol
    }

    class Board {
        -Cell[][] grid
        -int size
        +placeSymbol(int, int, Symbol)
        +isCellEmpty(int, int) boolean
        +isFull() boolean
    }

    class Game {
        -Board board
        -Player[] players
        -GameStatus status
        +makeMove(int, int)
    }

    Cell --> Symbol
    Player --> Symbol
    Game --> GameStatus
    Board *-- Cell
    Game *-- Board
    Game --> Player
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Check one cell | $O(1)$ | $O(1)$ | Index the grid by row and column. |
| Check lines through a move | $O(N)$ | $O(1)$ | At most four lines of length N. |
| Build the board | $O(N^2)$ | $O(N^2)$ | One cell per square. |

---

## Project Layout

```text
design-tic-tac-toe/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/tictactoe/
    │   ├── entities/
    │   │   ├── Board.java                 # initializeBoard(), placeSymbol()
    │   │   ├── Cell.java                  # symbol
    │   │   ├── Game.java                  # makeMove(), checkWin()
    │   │   └── Player.java                # name, symbol
    │   ├── enums/
    │   │   ├── GameStatus.java            # IN_PROGRESS, WINNER_X, WINNER_O, DRAW
    │   │   └── Symbol.java                # X, O, EMPTY
    │   ├── exceptions/
    │   │   └── InvalidMoveException.java  # Illegal turn or square
    │   └── TicTacToeDemo.java             # Run the course scenarios
    └── test/java/com/systemdesign/lld/tictactoe/
        └── TicTacToeTest.java             # Winning row and terminal state
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `entities` | [Board.java](./src/main/java/com/systemdesign/lld/tictactoe/entities/Board.java) · [Cell.java](./src/main/java/com/systemdesign/lld/tictactoe/entities/Cell.java) · [Game.java](./src/main/java/com/systemdesign/lld/tictactoe/entities/Game.java) · [Player.java](./src/main/java/com/systemdesign/lld/tictactoe/entities/Player.java) |
| `enums` | [GameStatus.java](./src/main/java/com/systemdesign/lld/tictactoe/enums/GameStatus.java) · [Symbol.java](./src/main/java/com/systemdesign/lld/tictactoe/enums/Symbol.java) |
| `exceptions` | [InvalidMoveException.java](./src/main/java/com/systemdesign/lld/tictactoe/exceptions/InvalidMoveException.java) |
| Main | [TicTacToeDemo.java](./src/main/java/com/systemdesign/lld/tictactoe/TicTacToeDemo.java) |
| Local test | [TicTacToeTest.java](./src/test/java/com/systemdesign/lld/tictactoe/TicTacToeTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-tic-tac-toe#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-tic-tac-toe#5-run-and-test)

From this folder, run the local check for **winning row and terminal state** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.tictactoe.TicTacToeTest
java -cp "$classes" com.systemdesign.lld.tictactoe.TicTacToeDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Winning row and terminal state

========== TIC TAC TOE ==========

 X | X | X 
-----------
 O | O | _ 
-----------
 _ | _ | _ 

Result: WINNER_X
Winner: Alice
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-tic-tac-toe#6-concurrency-and-thread-safety)

`Game.makeMove` synchronizes on the game instance. Checking the turn, placing the symbol and testing the outcome form one operation. A lock on an individual cell would still permit two moves on different squares in one turn.

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-tic-tac-toe#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Variable Board Size</summary>

```java
Game game = new Game(alice, bob, 5);
```

</details>

<details>
<summary>AI Opponent</summary>

```java
public interface MoveStrategy {
    int[] selectMove(Board board, Symbol symbol);
}
```

```java
public class RandomMoveStrategy implements MoveStrategy {
    private final Random random = new Random();

    @Override
    public int[] selectMove(Board board, Symbol symbol) {
        List<int[]> emptyCells = new ArrayList<>();

        for (int r = 0; r < board.getSize(); r++) {
            for (int c = 0; c < board.getSize(); c++) {
                if (board.isCellEmpty(r, c)) {
                    emptyCells.add(new int[]{r, c});
                }
            }
        }

        if (emptyCells.isEmpty()) {
            throw new IllegalStateException("No empty cells");
        }

        return emptyCells.get(random.nextInt(emptyCells.size()));
    }
}
```

```java
public class MinimaxMoveStrategy implements MoveStrategy {
    @Override
    public int[] selectMove(Board board, Symbol symbol) {
        int[] bestMove = null;
        int bestScore = Integer.MIN_VALUE;

        for (int r = 0; r < board.getSize(); r++) {
            for (int c = 0; c < board.getSize(); c++) {
                if (board.isCellEmpty(r, c)) {

                    board.placeSymbol(r, c, symbol);
                    int score = minimax(board, symbol, false);
                    board.placeSymbol(r, c, Symbol.EMPTY);

                    if (score > bestScore) {
                        bestScore = score;
                        bestMove = new int[]{r, c};
                    }
                }
            }
        }
        return bestMove;
    }

    private int minimax(Board board, Symbol aiSymbol, boolean isMaximizing) {

    }
}
```

```java
public void playAIMove() {
    Player current = getCurrentPlayer();
    if (current.getMoveStrategy() != null) {
        int[] move = current.getMoveStrategy().selectMove(board, current.getSymbol());
        makeMove(move[0], move[1]);
    }
}
```

</details>

<details>
<summary>Scoreboard</summary>

```java
public interface GameObserver {
    void update(Game game);
}

public class Scoreboard implements GameObserver {
    private final Map<String, Integer> scores = new HashMap<>();

    @Override
    public void update(Game game) {
        Player winner = game.getWinner();
        if (winner != null) {
            scores.merge(winner.getName(), 1, Integer::sum);
        }
    }

    public void printScoreboard() {
        System.out.println("===== SCOREBOARD =====");
        scores.forEach((name, wins) ->
            System.out.println(name + ": " + wins + " wins"));
    }
}
```

```java
private final List<GameObserver> observers = new ArrayList<>();

public void addObserver(GameObserver observer) {
    observers.add(observer);
}

private void notifyObservers() {
    for (GameObserver observer : observers) {
        observer.update(this);
    }
}

Scoreboard scoreboard = new Scoreboard();
for (int i = 0; i < 3; i++) {
    Game game = new Game(alice, bob, 3);
    game.addObserver(scoreboard);

}
scoreboard.printScoreboard();
```

</details>
