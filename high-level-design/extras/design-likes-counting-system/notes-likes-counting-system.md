---
title: Likes Counting System
tags: [hld, case-study, extras, counters, hot-key, stream-processing, idempotency]
difficulty: medium
last_revised:
---

# Likes Counting System

![[diagram-likes-counting-system.excalidraw]]

> [!summary] 30-second answer
> Two kinds of data. Each like is a row with post + person as its key: exact, and one per person. The count is only a number made from them. A real change sends +1 or −1 into a stream, an adder sums it up for a second, and one write changes the total. Reading takes counts for 50 posts from Redis at once. A nightly recount repairs small differences.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Like, take back, count, own heart | Suggestions, alerts | <100 ms, 1 per person, very popular posts |

## Numbers

| What | Working | Result |
|---|---|---|
| Likes | 2B a day, peak 5× | ~23K/s, ~116K/s |
| Counts shown | 100B a day, peak 3× | ~3.5M/s, but 50 per request → ~70K requests/s |
| Rows | 2B × 50 bytes × 365 | ~36.5 TB a year |

## API and data

- `PUT /posts/{id}/like` and `DELETE`: the wanted state, never "toggle"
- `GET /counts?ids=…` → count and `liked_by_me` for each
- `likes`: post + person (key), time. Spread by both, so a popular post doesn't fill one machine
- `counts`: post → number. Redis: the same, and my recent likes

## The two paths

**Like:** heart red at once → insert row → was it new? → `+1` → add up for 1 s → total → Redis.

**Show:** 50 posts → counts from Redis, "by me?" from my recent likes, else from the table.

## Four ways to count

| Way | Writes | Reads | For |
|---|---|---|---|
| Count the rows | Free | Slow | Checking |
| Number in the row | Wait in line | Fast | Small sites |
| 100 part numbers | Fast | Add 100 | No stream wanted |
| **Add up a stream** | Fast | Fast | Large sites, ~1 s old |

## Deep dive 1: only real changes

- `INSERT … ON CONFLICT DO NOTHING` says whether a row was new. Only then `+1`.
- Row saved, event lost? Read the changes from the database's own log (CDC), not from the service. So both always fit together.
- The adder can process an event again after a crash. So save the total **and** the place in the stream together.

## Deep dive 2: one very hot post

- Rows: no problem, spread by post + person.
- Stream: all events of one post in one part would overload it. So spread by chance, add up in many places first, then join per post.
- Reading: the service keeps the most popular counts in its own memory for a second.

## Deep dive 3: how exact?

- Own heart: at once and right, because the app shows its own action.
- Number: "1.2M" hides a second of delay.
- Below 1,000 people see each step. There the delay should stay small.
- At night: recount posts that changed, correct the difference.

## What if it breaks?

| Failure | What happens |
|---|---|
| Redis | Counts table, then refilled |
| Adder | Numbers stand still, nothing is lost |
| Likes table (one part) | App repeats, repeating is harmless |
| Kafka | The changes stay in the database log |

## Depth by level

- **Mid:** two tables, unique key, cache.
- **Senior:** adding up, hot posts, repeats.
- **Staff:** several regions, repair, saving of old likes, false likes.

## Test yourself

> [!question]- Why is "toggle" a bad API?
> If the answer gets lost and the app repeats, the like is taken back.

> [!question]- Why not only Redis `INCR`?
> It doesn't know who liked, so doubles count, and a crash can lose numbers.

> [!question]- Who liked this? How is the list shown?
> Read by post, newest first, page by page. This needs a second order of the data or an index.

> [!question]- Like and take back within a second. What happens?
> +1 and −1 cancel each other in the adder. No write at all.

> [!question]- Two regions take likes. How do you count?
> Each has its own part of the total. Shown is the sum, so nobody overwrites the other.
