---
title: Key-Value Store
tags: [hld, case-study, extras, consistent-hashing, quorum, replication, lsm-tree]
difficulty: hard
last_revised:
---

# Key-Value Store

![[diagram-key-value-store.excalidraw]]

> [!summary] 30-second answer
> Keys and machines are placed on a ring by hash. The next three machines own a key. Any machine takes a request and asks these three: wait for W on writing and R on reading. With R + W > 3 the newest version is among the answers. Machines find failures by gossip, keep writes for sleeping ones, and repair old copies on reading. Inside: log, memory table, sorted files.

## Scope

| In | Out | Quality targets |
|---|---|---|
| put, get, delete, grow, choose strictness | Queries, joins, transactions | 100 TB, 1M/s, <10 ms, always writable |

## Numbers

| What | Working | Result |
|---|---|---|
| Data | 100B × 1 KB × 3 copies | 300 TB |
| Machines | 300 TB ÷ 20 TB = 15 | At least 40 with room for load and failures |

## Different from a distributed cache

A cache may forget, and lives in memory. This store is the truth, on disk, and must survive failures.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Ring | `hash % n` | A new machine takes only ~1/n of the keys |
| No leader (Dynamo style) | Leader per part | Always writable, no pause for an election |
| LSM files | B-tree | Fast writing, disk writes in a row |

If you need "only one buyer gets it", use a leader with Raft instead. Say this trade-off aloud.

## Deep dive 1: ring and copies

- Each machine has ~200 points, so load is even and a failure is shared by many.
- Three copies on different machines, racks, and maybe regions.
- Every machine knows the full ring, through gossip.

## Deep dive 2: how many must answer?

| R | W | Effect |
|---|---|---|
| 1 | 1 | Fastest, may read old data or lose some |
| **2** | **2** | The usual choice |
| 1 | 3 | Fast reading, writing stops if one is down |

- R + W > N helps, but isn't perfect: two writes at the same time, or notes kept by a replacement machine, can still show old data.
- Two versions at once: **last one wins** (simple, can lose a write), or **vector clocks** (keep both, the application joins them, like two carts).

## Deep dive 3: repair

1. **Notes for later:** a neighbour stores writes for a sleeping machine and hands them over.
2. **On reading:** old copies get the newest version.
3. **In the background:** Merkle trees compare large ranges by a few hashes and copy only the differences.

## Deep dive 4: inside one machine

- **Write:** log → memory table → at 64 MB a sorted file.
- **Read:** memory → files from new to old. Bloom filters skip files without the key.
- **Merge:** joins files and drops old versions. Costs disk and CPU, so limit its speed.
- **Delete:** write a mark (tombstone). Remove it only after 10 days, when all copies know it.

## What if it breaks?

| Failure | What happens |
|---|---|
| One machine | Two of three still answer |
| Two owners of a key | W = 2 fails, or replacement machines take the write |
| Network split | Both sides take writes, joined later |
| Disk full by merging | Keep room free, alarm early |

## Depth by level

- **Mid:** ring, three copies, basic put and get.
- **Senior:** quorum, conflicts, repair, storage engine.
- **Staff:** several regions, hot keys, moving data under load, choosing Raft or not.

## Test yourself

> [!question]- Why 200 points per machine and not one?
> With one, pieces are very uneven, and the neighbour of a dead machine gets all its load.

> [!question]- Is R + W > N the same as strict consistency?
> No. It says the groups overlap. Without order for writes at the same time, results can still jump.

> [!question]- Why is reading slower than writing here?
> A read may look into several files. A write is one line in a log and one change in memory.

> [!question]- What can a Bloom filter get wrong?
> It may say "maybe here" wrongly, which costs one read. It never misses an existing key.

> [!question]- What is wrong with last one wins?
> Clocks differ. A write with a slow clock can disappear, although it came later.
