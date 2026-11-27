---
title: Locking Service
tags: [hld, case-study, extras, distributed-lock, consensus, lease, fencing]
difficulty: hard
last_revised:
---

# Locking Service

![[diagram-locking-service.excalidraw]]

> [!summary] 30-second answer
> Five machines keep a lock table and agree by majority (like ZooKeeper or etcd). A lock belongs to a session with a lease of 15 seconds, renewed every 5. If the owner dies, the next in line gets a signal. A paused owner can wake up and still believe it has the lock. So every lock comes with a number that only grows, and the protected system refuses older numbers.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Take, give back, expire, wait in line | Locks inside one program, reading locks | One owner, 2 of 5 may fail, <10 ms |

## Numbers

| What | Working | Result |
|---|---|---|
| Signs of life | 50,000 sessions ÷ 5 s | 10,000/s |
| Majority | 5 machines | 3 agree, 2 may fail |

## First question: what is the lock for?

| Purpose | If it fails | Good enough |
|---|---|---|
| **Save work** (don't calculate twice) | A bit of waste | Redis |
| **Correctness** (don't pay twice) | Real damage | Majority + fence number, or a rule in the database |

Often you need no lock at all: a unique key or `UPDATE … WHERE version = 7` does it.

## API and data

- `acquire(name, lease)` → owner and fence number, or busy
- `renew(session)`, `release(name, session)`: only by the owner
- Saved: name, session, number, waiting line

## The path

ask the leader → leader writes to its log → 2 followers save it too → lock is yours → work, with the number in each write → release → signal to the next one.

## Deep dive 1: why a fence number?

1. A gets the lock with 33 and is paused for 20 s.
2. The lease ends. B gets 34 and writes.
3. A wakes up and writes with 33 → the database refuses it, as it has seen 34.

```sql
UPDATE invoices SET state = 'sent', fence = 34
WHERE id = 7 AND fence <= 34;
```

"Check the lock before writing" doesn't help: the pause can come right after the check.

## Deep dive 2: three ways

- **Database row:** simple, uses what is there. Asking again and again costs some load.
- **Redis:** `SET lock value NX PX 15000`. Release only if the value is mine (small script). The copy may not know the lock yet when the first machine dies.
- **ZooKeeper:** each waiting worker creates a numbered node that disappears with its session. The smallest number has the lock. Each one watches only the node before it, so a release wakes up one worker, not 1,000.

## Deep dive 3: choosing the lease

- Short: quick after a crash, but a small pause loses the lock.
- Long: calm, but work stands still for longer after a crash.
- Usual: renew at a third of the time. If renewing fails, stop working **before** the lease ends.

## What if it breaks?

| Failure | What happens |
|---|---|
| Leader | New election in seconds, locks stay |
| Two of five | Goes on with three |
| Three of five | No new locks. Better none than two owners |
| Owner | Lease ends, next one |

## Depth by level

- **Mid:** lease, release only by the owner, Redis or database.
- **Senior:** fence number, majority, waiting line.
- **Staff:** when not to use locks, load of sessions, several regions.

## Test yourself

> [!question]- Why five machines and not four?
> Four also survive only one failure, as three must agree. An even number brings nothing.

> [!question]- Why must release check the owner?
> A slow A could otherwise open the lock that now belongs to B.

> [!question]- What is a deadlock here?
> A holds 1 and wants 2, B holds 2 and wants 1. Take them always in the same order, and let leases end.

> [!question]- The protected system can't check numbers. What then?
> Make the work harmless to repeat, or accept a small risk and say so.

> [!question]- Is one lock server with a disk enough?
> It is correct while it runs, but nobody works when it is down.
