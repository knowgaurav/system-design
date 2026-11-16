---
title: Distributed Cache
tags: [hld, case-study, infrastructure, caching, sharding, eviction]
difficulty: medium
last_revised:
---

# Distributed Cache

![[diagram-distributed-cache.excalidraw]]

> [!summary] 30-second answer
> Each server is a hash table plus a list ordered by last use, so get, set and removal all take a few steps. A key's hash gives one of 16,384 fixed slots, and a map says which server owns each slot. Clients hold the map and ask the right server directly. Every server has a copy in another zone, filled in the background, because losing a cached value only means a miss.

## Scope

| In | Out | Quality targets |
|---|---|---|
| get, set, delete, expiry, grow, survive failures | Lasting storage, queries, transactions | <1 ms, millions/s, loss is acceptable |

## Numbers

| What | Working | Result |
|---|---|---|
| Servers | 1 TB ÷ 50 GB usable | 20, or 40 with copies |
| Requests | 20 × 100K | 2M/s |
| Effect | 95% hits: 0.95 × 1 + 0.05 × 11 ms | ~1.5 ms on average instead of 10 |

The last 5% matter: from 95% to 90% hits means **twice** the load on the database.

## Inside one server

| Need | Structure |
|---|---|
| Find a key | Hash table |
| Know the longest unused | Doubly linked list: used → move to the front, full → drop the end |
| Expire | Check on reading + random samples in the background |

One thread for commands avoids locks. Memory is handed out in blocks of fixed sizes, so it doesn't break into useless gaps.

## The two paths

**Hit:** hash → slot → server → value.

**Miss:** service reads the database → writes to the cache with an expiry.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Slots or consistent hashing | `hash % servers` | From 20 to 21 servers, ~95% of keys would move. With slots only ~5% |
| Client knows the map | Proxy | Fewer steps. A proxy is simpler if there are many languages |
| Background copies | Wait for them | Speed. Loss is allowed here |
| Expiry on everything | Trust in deletes | Deletes get lost sometimes |

## Deep dive 1: cache and database out of step

The race:

1. A misses, reads price 500 from the database.
2. B changes it to 450 and deletes the cache entry.
3. A now writes 500 into the cache. **Wrong until it expires.**

Ways out:

- Short expiry: simple, wrong for a limited time.
- **Lease:** on a miss the cache gives A a ticket. B's delete cancels it, and A's write is refused.
- Version numbers: only accept a newer one.

Why delete instead of update? Two updates may arrive in the wrong order, a second delete does no harm.

## Deep dive 2: the crowd problems

| Problem | Fix |
|---|---|
| **Stampede:** popular key expires, 1,000 requests go to the DB | One loads, others wait or get the old value |
| **Avalanche:** many expire together | Expiry ± random 10% |
| **Ghosts:** keys that don't exist | Remember "nothing" briefly, or a Bloom filter |
| **Hot key:** one key overloads one server | One second in local memory, or copies `key#1…#10` |

## Deep dive 3: adding a server

1. New server joins, gets some slots assigned.
2. Keys of a slot are moved while requests continue.
3. During the move the old server answers "ask over there".
4. The map gets a new version, clients update.

If a client uses an old map, the server says "not mine, ask server 7" and sends the new map.

## What if it breaks?

| Failure | What happens |
|---|---|
| Server | Its copy becomes main after a majority agrees. Seconds |
| Network split | The side without a majority stops accepting writes |
| Whole cluster | The database gets everything. Limit requests, warm up slowly |

## Depth by level

- **Mid:** hash table + list, spreading keys, expiry.
- **Senior:** slots, copies, race, stampede.
- **Staff:** moving data live, memory waste, several customers on one cluster, regions.

## Test yourself

> [!question]- Why a doubly linked list?
> A used entry is taken out of the middle and put in front, in one step, only possible if it knows both neighbours.

> [!question]- Do expired keys use memory?
> Until someone reads them or a random check finds them. That's why both exist.

> [!question]- LRU or LFU?
> LRU for most. LFU if a big one-time scan would otherwise push out everything popular.

> [!question]- When is a cache a bad idea?
> Few repeats, constantly changing data, or when a wrong value costs money.

> [!question]- The hit rate falls from 95% to 80%. What does the database see?
> Four times the load: 20% instead of 5%.
