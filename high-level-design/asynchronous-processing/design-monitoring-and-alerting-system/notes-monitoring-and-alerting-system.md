---
title: Monitoring and Alerting
tags: [hld, case-study, async, time-series, observability, alerting]
difficulty: medium
last_revised:
---

# Monitoring and Alerting

![[diagram-monitoring-and-alerting-system.excalidraw]]

> [!summary] 30-second answer
> Collectors ask every server for its numbers once a minute and send them through Kafka to a time series database, which packs a value into about 2 bytes. Dashboards read from it. A rule checker asks every 30 seconds whether a limit has been passed for long enough. An alert manager groups, silences and forwards to the person on call. Something outside watches whether the monitoring itself is alive.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Collect, store, charts, rules, alerts | Log search, tracing, automatic repair | 1–2 min fresh, survives others' failures, cheap for a year |

## Numbers

| What | Working | Result |
|---|---|---|
| Values | 10K servers × 100 ÷ 60 s | ~17K/s |
| Series | 10K × 100 | 1M |
| Raw | 17K × 150 B × 86,400 | ~216 GB/day |
| Packed | 1.44B values × 2 B | ~3 GB/day |

**The number of series is the real cost**, not the number of values. Each needs memory and an index entry.

## Data

- **Series** = name + labels: `http_errors{service="pay", zone="b"}`
- **Value** = time + number
- Index: label → series. A question first finds its series, then reads their blocks
- Rules, silences, on-call plans: PostgreSQL

| Kind | Example | Question |
|---|---|---|
| Counter | Requests so far | How fast does it grow? |
| Gauge | Memory used now | How high is it? |
| Histogram | Requests per time range | What do the slowest 1% take? |

## The paths

**Numbers:** server → collector → Kafka → database (memory, then blocks) → archive.

**Alert:** rule → over the limit → "pending" → long enough → manager → person.

## Decisions to defend

| | Pull (we ask) | Push (they send) |
|---|---|---|
| Server is dead | Noticed at once | Silence, must be checked |
| Short jobs | Missed | Fine |
| Behind a firewall | Difficult | Easy |
| Too much data | We set the speed | They can flood us |

Pull for servers, push for short jobs.

## Deep dive 1: storage

- Newest 2 hours in memory, plus a file for recovery after a crash.
- Then a finished block, never changed. Merged into larger ones later.
- **Packing:** times mostly have the same gap, so store the change of the gap. Neighbouring values are similar, so store only differing bits.
- Deleting old data is throwing away whole blocks.
- **Thinning:** 1-minute values for 15 days, 5-minute for 3 months, hourly for a year. Keep min, max, sum, count. Averages of averages are wrong.

## Deep dive 2: too many series

- Label `user_id` with 1M people × 100 numbers = 100M series. It kills the database.
- Allowed as labels: things with few values (service, zone, status).
- Limits per team, refuse new series above them, and show who creates the most.
- Details about single people belong in logs.

## Deep dive 3: alerts people trust

- Alert on **what users feel**: errors, slowness, no traffic. CPU is a hint for the search, not a reason to wake someone.
- "For 5 minutes" removes spikes. A lower limit for ending avoids flicker.
- **Group** by cause, **suppress** followers (database down → hide its 40 services), **silence** during planned work.
- Every alert says what to do. An alert nobody acts on gets deleted.
- Rate of using up the error budget: fast → call, slow → ticket.

## Who watches the watcher?

- Two equal pairs collect and check independently. The alert manager removes doubles.
- A constant "I'm alive" goes to another provider. If it stops, that one calls.
- Don't run it on the platform it watches, and keep phone numbers outside too.

## What if it breaks?

| Failure | What happens |
|---|---|
| Database node | Its copy, Kafka fills the gap |
| Collector | Another takes over its servers |
| Heavy question | Time limit, own machines for alerts |
| Wave of alerts | Grouping, one message |

## Depth by level

- **Mid:** collect, time series store, rules, sending.
- **Senior:** packing, thinning, pull or push, too many series.
- **Staff:** alert quality, cost, many teams, regions, independence.

## Test yourself

> [!question]- Why is the average response time misleading?
> 99 fast and 1 very slow request look fine on average. Look at the slowest 1%.

> [!question]- Can you average the "slowest 1%" of ten servers?
> No. Add up their histograms and calculate from the total.

> [!question]- A chart has a gap at 03:00. Failure or no data?
> Unknown is not zero. Show the gap, and have a rule for missing data.

> [!question]- Is Kafka needed at 17K values a second?
> Not for the volume. It helps with outages and further readers. For a small system leave it out.

> [!question]- Why are alerts checked in the store and not in the stream?
> Simpler, and rules use the same language as charts. A stream is worth it if seconds matter.
