---
title: Top K
tags: [hld, case-study, stream-processing, heavy-hitters, sliding-window]
difficulty: hard
last_revised:
---

# Top K

![[diagram-top-k.excalidraw]]

> [!summary] 30-second answer
> Split the view stream by video, so each video is counted in one place. Each counter keeps running totals per window: add the new minute, remove the one that just became too old. Each also keeps its own top 1,000. A merger combines these short lists into the final one and writes it to Redis. Reading is a single lookup.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Top K up to 1,000 for hour, day, month, all time | Countries, recommendations, fake views | ~1 minute fresh, <100 ms, correct counts |

## Numbers

| What | Working | Result |
|---|---|---|
| Views | 70B a day | ~810K/s |
| Counters | 1B videos × 16 B | 16 GB per window |
| Merge | 100 counters × 1,000 | 100K entries, milliseconds |
| Sketch | 2.7M × 5 × 8 B | ~110 MB |

16 GB split over 100 workers is 160 MB each. **So exact counting is possible here.** Say this before suggesting an estimate.

## API and data

- `GET /top?window=hour&k=100`. `400` above 1,000.
- Kafka: views, split by video.
- Workers' local state: running total per video and window.
- Minute counts: `video + minute → views`, kept 30 days.
- Redis: one sorted list per window.

## The two paths

**Write:** view → Kafka → count per minute → running totals → local top 1,000 → merge → Redis.

**Read:** list from Redis → first K → short cache.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Count in a stream | Update a row per view | Hot rows lock, and 810K/s is too much |
| Split by video | Split randomly | Local top lists are only valid if a video is counted in one place |
| Running totals | Recount each window | A month has 43,200 minutes |
| Prepared lists | Sort on request | Reading becomes trivial |

## Deep dive 1: why merging is correct

Take a video in the true top 1,000. On its worker, every video ahead of it is also ahead of it overall. There are fewer than 1,000 of those. So it must be in its worker's top 1,000.

**This breaks if a video's views are spread over workers.** A video ranked 1,001st everywhere could be first in total.

## Deep dive 2: sliding windows

- Every minute: `total += new minute − minute that left`.
- The month window needs minute counts from 30 days ago, so read them back from storage.
- Saving work: use hours or days as steps for long windows. Nobody notices one minute in a month.
- A video may fall out of the top without any new view. So check after subtracting too.

## Deep dive 3: hot videos and estimates

- **Hot video:** spread its views over, say, 10 sub-keys, count each minute there, then send 10 small sums to its one real counter.
- **Count-min sketch:** several rows of counters. Each view adds one in every row. The answer is the smallest. It can be too high, never too low.
- Sketch + a small heap of candidates finds the biggest ones with fixed memory. Use it for huge numbers of different items, such as search words or addresses.

## Counting exactly once

- Save progress in Kafka and the counts together in one checkpoint.
- After a crash, restore both and read again.
- Players may repeat an event: remember `event_id` for a short time.

## What if it breaks?

| Failure | What happens |
|---|---|
| Worker | Restores its checkpoint, catches up |
| Merger | Old lists remain, with their time shown |
| Redis | A copy, or the next write fills it again |
| Late views | Wait briefly, later ones count for all time only |

## Depth by level

- **Mid:** stream, counters, Redis list.
- **Senior:** windows, merge proof, hot keys, exactly once.
- **Staff:** when an estimate is enough, cost of the month window, back-filling after a bug.

## Test yourself

> [!question]- Why does each worker keep 1,000 and not 10?
> All of the top 1,000 could be on the same worker.

> [!question]- When is a sketch the better choice?
> When there are too many different items for exact counters, and a small error is fine.

> [!question]- What is wrong with one Redis sorted set for all views?
> One key on one node: 810K updates a second and 1B members don't fit. And old minutes can't be removed.

> [!question]- Someone asks for "last 37 minutes". Possible?
> Not from prepared lists. It would need minute counts and a slower query. Offer fixed windows.

> [!question]- How would you add "per country"?
> Count by video + country, one list per country. Counters grow, so keep only larger ones exact.
