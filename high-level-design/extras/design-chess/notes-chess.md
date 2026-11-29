---
title: Online Chess
tags: [hld, case-study, extras, real-time, matchmaking, game-state, websocket]
difficulty: medium
last_revised:
---

# Online Chess

![[diagram-chess.excalidraw]]

> [!summary] 30-second answer
> The matchmaker pairs players with near ratings from a pool per game speed. Each game lives on exactly one game server, which is the judge: it checks the move number, the rules and the clock, saves the move, and then tells both. After a crash another server builds the board again from the saved moves. Viewers get the moves by a separate way, for large games through a CDN.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Pairing, moves, clocks, viewers, rating | Computer opponents, tournaments | <100 ms, no wrong board, survives crashes |

## Numbers

| What | Working | Result |
|---|---|---|
| Moves | 500K games, one per 5 s | 100K/s |
| Data | 10M × 80 × 8 bytes | 6.4 GB a day: tiny |
| Memory | 500K games × ~2 KB | 1 GB: connections are the load, not boards |

## API and data

- WebSocket: `move {game, number, move}`, `resign`, `draw_offer`
- In memory: board, turn, clocks, number
- `moves`: game + number (unique). `games`: players, result, speed. `ratings` per speed
- Redis: pools sorted by rating, and which server has which game (with lease)

## The two paths

**Pairing:** pool of my speed → ±25 → wider with time → take both in one step → choose a server → colours.

**Move:** right number? → my turn? → allowed? → clock → save → to both → to viewers.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| One server per game | Any server + database | Clear order, no locks, quick |
| Save before answering | Save at the end | Nobody loses a game through our crash |
| WebSocket | Asking again and again | Moves come at any moment |

## Deep dive 1: clock

- The server notes when it sent the last move and when the answer came.
- Used time = difference − measured network delay, with a small limit so nobody can cheat with it.
- Apps count down only for showing, and correct with each move.
- A timer on the server ends the game at zero, even if no message comes. Can the other side still win at all? If not, it is a draw.

## Deep dive 2: connection and crash

- **Player drops out:** clock runs. Back within 60 s: "I know up to 22" → rest of the moves and clocks.
- **Server crash:** lease ends → another one takes the game → reads the moves → clocks go on from the last move, the pause isn't counted.
- The old server wakes up: its lease is over, and the unique move number stops double writing.

## Deep dive 3: rating

- Elo: expected = 1 ÷ (1 + 10^((opponent − me) ÷ 400)).
- 1500 against 1400: 0.64. Win with K = 10: +3.6. Loss: −6.4.
- **Glicko** also stores how sure the number is. New players move quickly, regular ones slowly.
- Once per game: save result and rating change in one transaction with the game ID as key.

## Deep dive 4: viewers

- Up to some thousand: by Pub/Sub and gateways.
- World final: a small file with all moves, renewed each second, through the CDN.
- Some seconds of delay also help against secret hints to players.

## What if it breaks?

| Failure | What happens |
|---|---|
| Game server | Another one, a few seconds of pause |
| Matchmaker | Running games don't notice |
| Move database | Moves can't be accepted, clocks stop |
| Pub/Sub | Only viewers wait |

## Depth by level

- **Mid:** WebSocket, game server, rules on the server.
- **Senior:** clock, crash, repeats, pairing.
- **Staff:** cheating, regions, final with 500,000 viewers.

## Test yourself

> [!question]- Players are in India and Brazil. Where does the game run?
> In a region between them, so both have a similar delay. Or pair near players first.

> [!question]- Why isn't the board sent with each move?
> Not needed: number and move are enough. A gap in the numbers leads to a full reload.

> [!question]- How do you find computer help?
> Compare moves with a strong program, look at even thinking times and strange jumps in rating. People decide in the end.

> [!question]- Could it be done without game servers in memory?
> Yes, for slow games by the day: load, check, save with a version. Clocks for fast games are harder.

> [!question]- Why a pool for each speed?
> Someone can be strong with an hour and weak with a minute. Ratings differ too.
