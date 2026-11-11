---
title: Ad Click Aggregator
tags: [hld, case-study, stream-processing, exactly-once, olap, reconciliation]
difficulty: hard
last_revised:
---

# Ad Click Aggregator

![[diagram-ad-click-aggregator.excalidraw]]

> [!summary] 30-second answer
> The click service writes each click to Kafka and redirects the user right away. A stream job drops repeats, groups clicks into minutes by the time they happened, and writes totals to a column store for dashboards. All raw clicks also go to cheap storage, and a nightly job counts them again. That second count is what the bill is based on.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Record clicks, counts per ad and minute, filters, late clicks up to 24 h | Choosing ads, fraud models, payment | No loss, no double count, 1–2 min delay, 350K/s |

## Numbers

| What | Working | Result |
|---|---|---|
| Clicks | 10B ÷ 86,400, peak 3× | ~116K/s, ~350K/s |
| Raw data | 10B × 150 B | 1.5 TB/day |
| Totals | 1M combinations × 1,440 minutes × 100 B | 144 GB/day at most |
| IDs for 24 h | 10B × 24 B | 240 GB, more in practice |

Writes are enormous, questions are few but wide. That suggests **a log + a column store.**

## API and data

- `GET /click?ad&click_id&signature` → `302` to the advertiser.
- `GET /ads/{id}/clicks?from&to&by=minute&country=IN`
- Raw click: id, ad, campaign, country, device, time of click, time of arrival.
- Totals table: `ad, minute, country, device → clicks`, split by day, sorted by ad.

## The two paths

**Fast:** Kafka → Flink (repeats, minutes) → ClickHouse → dashboard.

**Exact:** Kafka → S3 → nightly recount → replaces that day's totals → bill.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Server redirect | Count in the browser | Blockers and closed tabs lose events |
| Kafka first | Straight to the database | Absorbs peaks, and can be read again |
| Fast and exact | One path | Different promises: quick, or provable |
| Column store | Row database | Reads only needed columns, compresses well |

## Deep dive 1: no click twice

- `click_id` is created **when the ad is shown**, and signed. One view can give at most one click, and it can't be invented.
- Flink keeps IDs for the window. A Bloom filter in front answers most cases, and only a "maybe" needs a lookup.
- Split by `click_id` for removing repeats, then by ad for counting. A repeat always meets its twin.

## Deep dive 2: time and lateness

- **Two times:** when it happened, when it arrived. Always count by the first.
- **Watermark:** the job's statement "I think I have everything up to 10:04". Then the minute is published.
- Later clicks change the total and publish it again.
- After 24 hours they go to a separate list, and the nightly job decides.

## Deep dive 3: exactly once

- Flink saves its state and its Kafka position together. After a crash it goes back to both.
- Output is written again after that, so it must be harmless: **replace** the total for `ad + minute`, don't add.
- End to end this gives a correct result even though parts of the work are done twice.

## Hot ads

A big campaign can be a large share of all clicks. Split its key into `ad#0 … ad#15`, count each, then add 16 numbers.

## What if it breaks?

| Failure | What happens |
|---|---|
| Click service | Others behind the balancer. If Kafka is unreachable, write to local disk and send later |
| Flink | Checkpoint, read again |
| ClickHouse | Data waits in Kafka |
| Counts differ | Nightly result wins, alarm above 0.1% |
| Bug in the logic | Run again from raw clicks |

## Depth by level

- **Mid:** queue, stream, totals, store for analysis.
- **Senior:** repeats, late events, hot ads, exactly once.
- **Staff:** reconciliation as a product, privacy and retention, cost, back-filling.

## Test yourself

> [!question]- Why keep raw clicks if we have totals?
> To fix mistakes, answer disputes, and add new ways of grouping later.

> [!question]- Why isn't Kafka's "exactly once" enough?
> It covers Kafka itself. The write to another database needs its own protection.

> [!question]- A phone was offline for 3 hours. Where does its click count?
> In the minute it happened, and that total is replaced.

> [!question]- Would you redirect before writing to Kafka?
> Write first, with a very short time limit. It adds a few milliseconds and avoids losing paid clicks.

> [!question]- How would you handle fraud?
> Mark suspicious clicks, don't delete them. Leave them out of the bill, and keep the evidence.
