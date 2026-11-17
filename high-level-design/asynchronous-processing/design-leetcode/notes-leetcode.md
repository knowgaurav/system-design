---
title: LeetCode
tags: [hld, case-study, async, sandbox, queue, leaderboard]
difficulty: medium
last_revised:
---

# LeetCode

![[diagram-leetcode.excalidraw]]

> [!summary] 30-second answer
> A submission is saved, its ID goes into a queue, and the API answers at once. Runners take jobs and execute the code in a tiny virtual machine without network, with limits set from outside, then throw it away. The browser asks for the result every second. For contests there is a separate queue, runners started early, and a ranking in a Redis sorted set.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Problems, submit, judge, contests, ranking | Discussions, payments, copy detection | Result in ~5 s, safe, 100K in a contest, nothing lost |

## Numbers

| What | Working | Result |
|---|---|---|
| Submissions | 100K people × 5 ÷ 90 min | ~93/s on average |
| Peak | assumed 10× | ~1,000/s |
| CPU | 1,000/s × 2 s | 2,000 cores at the peak |

The website is simple. **The cost and the danger are in running code.**

## API and data

| Call | Notes |
|---|---|
| `GET /problems/{id}` | Cached, on a CDN |
| `POST /submissions` | `202` + ID. One every few seconds per person |
| `GET /submissions/{id}` | Status, or the verdict |

- PostgreSQL: problems, submissions, contest results
- S3: hidden tests, with a version. Runners keep a local copy
- Redis: ranking

## The path of a submission

save → queue → runner → compile → tests → verdict → stored → ranking.

**Save before queueing.** If the queue message gets lost, a job finds submissions that wait too long and sends them again.

## Decisions to defend

| Box | Start | Safety | Remark |
|---|---|---|---|
| Container | ~50 ms | Shares the kernel | Not enough alone for strangers' code |
| Full VM | Many seconds | Strong | Too slow and heavy |
| **Tiny VM (Firecracker) or gVisor** | ~0.1 s | Strong | Best mix |

- **Asking every second or push?** 100K people × 1 request/s for about 3 seconds each is fine from a cache. Push saves little here.
- **Separate queues** for contest, normal and slow languages.

## Deep dive 1: safe execution

1. No network, read-only files, normal user, few system calls.
2. CPU time, real time, memory, number of processes and size of output are limited **from outside**.
3. Real time too: a program that sleeps uses no CPU.
4. Input goes in, output comes out. Expected answers never enter the box, or someone would read them.
5. Runners live in their own network without access to the database.

## Deep dive 2: judging

- Compile once, run test by test, stop at the first failure.
- Compare smartly: spaces at the end don't matter, decimals within a tolerance, sometimes several answers are right (own checker).
- Times differ between machines. Use one type of machine, one core per run, and give slower languages more time.
- Save which version of tests was used. A wrong test means judging again.

## Deep dive 3: contests

- The start time is known: warm up runners, load tests, fill caches.
- The queue takes the wave. If the line is long, show the position.
- **Penalty time counts from sending**, so a long line isn't unfair.
- Ranking score: `problems × big number − penalty minutes`. Top page cached for a second.
- Final results come from the database, not from Redis.

## What if it breaks?

| Failure | What happens |
|---|---|
| Runner | Job returns after a time limit |
| Same job twice | Same ID, result replaced |
| Queue | Submissions are in the database, send again |
| Job breaks every runner | After 3 tries: "internal error", and an alarm |

## Depth by level

- **Mid:** queue, runners, limits, asking for results.
- **Senior:** isolation, contest peaks, repeats, ranking.
- **Staff:** cost of standby machines, escape attempts, fair times, regions.

## Test yourself

> [!question]- Why isn't a time limit inside the program enough?
> The program is written by the attacker. The limit must come from outside.

> [!question]- Would you reuse a box for the next person?
> No. Files or processes could remain. Keep fresh ones ready instead.

> [!question]- Someone prints the hidden inputs as output. What do you do?
> Limit the output, and show only a short part of failing tests. Expected answers were never in the box.

> [!question]- Autoscaling reacts within 3 minutes. Enough for contests?
> No, the wave is there in seconds. Start by the calendar.

> [!question]- Why does the queue carry only the ID?
> Small messages, one truth, and the code can be judged again later from the database.
