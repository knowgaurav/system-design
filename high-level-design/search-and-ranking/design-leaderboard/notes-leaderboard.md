---
title: Real-Time Leaderboard
tags: [hld, case-study, ranking, redis, fan-out, websocket]
difficulty: medium
last_revised:
---

# Real-Time Leaderboard

![[diagram-leaderboard.excalidraw]]

> [!summary] 30-second answer
> Save each score event to Kafka, then add it to a Redis sorted set, which keeps players in order and gives any rank in log time. Don't push every change. Twice a second a publisher compares the top 100 with the last version and sends only the differences, first to 100 gateways and from there to millions of viewers.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Update score, top 100, my rank, live view | The game, cheating, prizes | <500 ms to screen, 10K updates/s, 10M viewers, no lost score |

## Numbers

| What | Working | Result |
|---|---|---|
| Every change to every viewer | 10K × 8M | 80B sends/s, impossible |
| Two batches a second | 2 × 8M | 16M sends/s |
| Gateways | 10M ÷ 100K each | 100, so ~160K sends/s each |
| Board size | 1M players × ~100 B | ~100 MB |

10,000 writes a second is comfortable for one Redis. **The fan-out is the whole problem.**

## API and data

| Call | Notes |
|---|---|
| `POST /scores` | From the game server only. `event_id` stops repeats |
| `GET /boards/{id}?top=100` | Or `?around=player` for neighbours |
| WebSocket topics | `top100`, `player:77` |

| Redis | Cost | For |
|---|---|---|
| `ZINCRBY` | log n | Add points |
| `ZREVRANGE 0 99` | log n + 100 | Top 100 |
| `ZREVRANK` | log n | My rank |

PostgreSQL keeps events and final results. Redis can always be rebuilt from them.

## The two paths

**Score:** game server → check → Kafka → sorted set → new score and rank as the answer.

**Watch:** join → full list with a number → changes with rising numbers.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Sorted set | `SELECT count(*) WHERE score > …` | The count reads every better player |
| Steady updates (500 ms) | Instant push | Same feeling, a tiny part of the traffic |
| Differences | Whole list | A few changed rows instead of 100 |
| Tree of servers | One sender | No single machine reaches 8M people |

## Deep dive 1: ties

- A sorted set orders equal scores by name, which feels unfair.
- Put the time into the score: `points × 2^k + (max_time − time)`. Higher points win, and among equals the earlier one.
- A Redis score is exact only up to 2^53. Check that points and time fit in that together.

## Deep dive 2: very many players

- One board of 1M is fine. At 100M+, or many writes, split it.
- **Split by score range:** the top lives in one part, and a rank is my position + sizes of all higher parts. Players must move between parts.
- **Split by player:** easy writes. For the top 100, take each part's top 100 and merge. An exact rank must ask all parts.
- For players far from the top, an estimate from a count per score range is good enough.

## Deep dive 3: daily and weekly boards

- One key per period: `board:2026-W52`. Add points to each, set an expiry.
- At the end of a period, store the result before the key expires.
- For friends: get scores of my friends, sort in the service. No extra board needed.

## What if it breaks?

| Failure | What happens |
|---|---|
| Redis primary | A copy takes over. Events of the last moment are played again from Kafka |
| Repeated event | Known `event_id`, nothing added |
| Gateway | Viewers reconnect at random times and get a full list |
| Overload in the last minute | One update a second, top 20 only |

## Depth by level

- **Mid:** sorted set, API, push instead of polling.
- **Senior:** fan-out maths, batches, differences, ties, rebuild.
- **Staff:** splitting, several regions, fairness, cost per viewer.

## Test yourself

> [!question]- Kafka or Redis first?
> Kafka. If Redis fails afterwards, the event is played again. The other way round, a score could vanish.

> [!question]- A viewer misses one message. How do they notice?
> The numbers have a gap. They ask for a full list and continue from there.

> [!question]- Why must scores come from the game server?
> Anything from the player's device can be faked.

> [!question]- Can one Redis key be split automatically by the cluster?
> No. One key lives on one node, so you must make several keys yourself.

> [!question]- Would a CDN help?
> For the top 100, yes: a file refreshed every second serves huge crowds cheaply, if a second of delay is fine.
