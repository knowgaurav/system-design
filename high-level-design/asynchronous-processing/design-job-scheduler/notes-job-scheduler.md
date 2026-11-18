---
title: Job Scheduler
tags: [hld, case-study, async, scheduling, locking, fault-tolerance]
difficulty: medium
last_revised:
---

# Job Scheduler

![[diagram-job-scheduler.excalidraw]]

> [!summary] 30-second answer
> Jobs are rows with an indexed "next run" time. Several tickers look every second for due rows, lock them with SKIP LOCKED, write a run, move the time forward, and put the run into a queue, all without two of them taking the same job. Workers do the work and send signs of life. A watcher starts silent runs again. Since a worker can die after the work but before the report, jobs must be safe to repeat.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Once, repeating, pause, run now, tries, history | Job chains, the job's code | Seconds of delay, never forgotten, rarely twice, 99.99% up |

## Numbers

| What | Working | Result |
|---|---|---|
| Jobs | 10M × 1 KB | 10 GB, one PostgreSQL is enough |
| Starts | 100M a day | ~1,200/s |
| Full hours | 10× | ~12K/s |
| History | 100M × 200 B | 20 GB/day, delete by day |

**The peak is made by people:** everyone chooses 09:00 and midnight.

## API and data

| Call | Notes |
|---|---|
| `POST /jobs` | Name, target, schedule, time zone, tries, time limit |
| `POST /jobs/{id}/pause`, `/run` | |
| `GET /jobs/{id}/runs` | History |

- `jobs`: schedule, zone, `next_run_at`, state
- `runs`: job, planned time, try, worker, last sign of life, result. **Unique: job + planned time + try**

## The path

due → ticker → run written + next time set → queue → worker → signs of life → done.

## Decisions to defend

| Way to find due jobs | Good | Weak |
|---|---|---|
| Timers in memory | Exact | Lost on restart, hard to share |
| One leader looks | Simple | Pause when it dies, one speed |
| **Several tickers + SKIP LOCKED** | No pause, grows | Needs a database that can do it |

Queue between ticker and worker: the clock must never wait for a job.

## Deep dive 1: start once

```sql
BEGIN;
SELECT id, next_run_at FROM jobs
WHERE state = 'active' AND next_run_at <= now()
ORDER BY next_run_at LIMIT 500 FOR UPDATE SKIP LOCKED;
-- for each: write a row into runs, calculate the following time
UPDATE jobs SET next_run_at = :following WHERE id = :id;
COMMIT;
```

- Crash before `COMMIT`: nothing happened, another ticker takes it.
- Crash after `COMMIT`, before the queue: the run says "waiting". A small job sends such runs again.
- **Calculate the next time from the planned time, not from now.** Otherwise 09:00 becomes 09:01, 09:02, …

## Deep dive 2: do once?

- **Impossible to guarantee from outside.** The worker may finish and die before it says so.
- So: at least once, and the job gets a key (`job + planned time`) to notice repeats.
- Worker sends a sign of life every 10 s. After 30 s of silence a new try with a higher number starts.
- An old worker wakes up again? Its number is lower, so its report is refused. The target system should check the number too.

## Deep dive 3: time is difficult

- Store the zone's name (`Asia/Kolkata`), not only the difference to UTC.
- **Clock change:** 02:30 may be missing (run at 03:00) or come twice (run once).
- "Monthly on the 31st": say clearly what happens in February.
- After an outage: run once, run all missed, or skip. Backups: once. "Good morning" mails: skip.
- Servers' clocks must be in step. Use the database's time to decide.

## What if it breaks?

| Failure | What happens |
|---|---|
| Ticker | The others continue |
| Worker | New try after 30 s |
| Database primary | Copy takes over, jobs start some seconds late |
| Job always fails | Tries with growing pauses, then alarm, and maybe pause the job |
| One customer starts 1M jobs | Limits and own share of workers |

## Depth by level

- **Mid:** table, ticker, queue, workers, tries.
- **Senior:** locking, signs of life, repeats, full hours.
- **Staff:** many customers, splitting, very short intervals, regions, missed runs.

## Test yourself

> [!question]- What does SKIP LOCKED bring over a normal lock?
> Other tickers don't wait at a locked row, they take the next ones. So they really share the work.

> [!question]- Why not write 365 runs ahead for a daily job?
> A change of schedule would have to correct them all. One "next time" is enough.

> [!question]- A job needs 10 minutes and starts every 5. What now?
> The owner chooses: skip, wait, or run side by side. Skipping is the safest default.

> [!question]- When would you leave PostgreSQL?
> At many tens of thousands of starts a second. First split jobs by a number over several databases.

> [!question]- How do you see that the scheduler itself is fine?
> Measure planned time against real start. And a test job that must report every minute.
