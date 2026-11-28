---
title: CI/CD Pipeline
tags: [hld, case-study, extras, job-queue, isolation, deployment, orchestration]
difficulty: hard
last_revised:
---

# CI/CD Pipeline

![[diagram-cicd-pipeline.excalidraw]]

> [!summary] 30-second answer
> A push sends a signed message. The planner reads the file with the steps and puts every job into the queue whose earlier jobs have passed. Runners take jobs, each in a new small virtual machine that is thrown away afterwards. The result is built once and stored under its content hash. The deployer brings exactly this result to 1%, 10% and 100% of users, and goes back by itself if errors rise.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Start, build, test, keep, go live, go back, logs | Code hosting, review | <10 s to start, strangers' code locked in, no lost jobs |

## Numbers

| What | Working | Result |
|---|---|---|
| At the same time | 1M × 8 min ÷ 1,440 min | ~5,600, rush hour 3× ~16,700 |
| Results | 1M × 200 MB | 200 TB a day, so delete old ones |

## API and data

- Message from the code host, with a signature and a unique ID
- `pipelines`, `jobs` (state, attempt, sign of life), `artifacts` (hash, signature)
- States of a job: waiting → ready → running → passed, failed, stopped, lost
- PostgreSQL is the truth. The queue is only a quick way to it

## The two paths

**Build:** message → plan → queue → runner → get code and cache → steps → result and logs → state → next jobs are ready.

**Go live:** choose result → 1% → measure → more → 100%.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Small VM per job | Container on a shared machine | Containers share the kernel. Strangers' code needs a harder wall |
| Workers take jobs | Being sent jobs | They know best whether they are free |
| Build once | Again for each stage | Tested = live |

## Deep dive 1: running unknown code

- New VM, used once, limits for time, CPU and memory.
- Network: only allowed addresses.
- Secrets only for jobs that need them, never for changes from outside the team, and hidden in the logs.
- Best without saved secrets: the job proves who it is and gets a key for 15 minutes.

## Deep dive 2: fast enough

- **Keep warm machines** for the usual load, more by length of the queue.
- **Cache** libraries by the hash of the lock file.
- **Split tests** by their last duration, so all parts end together.
- Run only tests that the change can affect. All of them before going live.

## Deep dive 3: going live safely

| Way | Extra cost | Way back |
|---|---|---|
| Rolling | Hardly any | Minutes |
| Blue-green | Double for a while | Seconds |
| Canary | Little | Seconds, few people affected |

- Database changes in two steps: first add, later remove. Old and new version must both work in between.
- Switch features on separately from the release (feature flags).

## What if it breaks?

| Failure | What happens |
|---|---|
| Runner | No sign of life → again on another, max. 3 attempts |
| Planner | Another one reads the states and goes on |
| Deploying stops half way | State is saved, go on or go back |
| Result store | Running servers don't care, new releases wait |

## Depth by level

- **Mid:** queue, runners, states, results.
- **Senior:** separation, fair queue, cache, ways to go live.
- **Staff:** supply chain (signed results), cost, thousands of teams, own runners at customers.

## Test yourself

> [!question]- Is it bad if a build job runs twice?
> No, the result is stored by content. Going live twice must be prevented by a lock per target.

> [!question]- Why isn't the queue the truth?
> It forgets finished jobs, and can deliver twice. The database knows each state.

> [!question]- Two pushes shortly after each other. What do you do?
> Stop the older test run. But never stop a release in the middle.

> [!question]- How do live logs work?
> The runner sends pieces with numbers. They are shown by WebSocket and stored in S3 at the end.

> [!question]- What is the first thing you measure after 1%?
> Errors and slow answers, compared with the old version at the same time.
