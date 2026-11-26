---
title: Time Series Database
tags: [hld, case-study, extras, time-series, compression, storage-engine, downsampling]
difficulty: hard
last_revised:
---

# Time Series Database

![[diagram-time-series-database.excalidraw]]

> [!summary] 30-second answer
> Values go to a log on disk and to memory, which holds the last two hours. Then they become a closed, compressed block. Blocks are merged, made coarser with age, and deleted as whole files. An index finds series by labels. Series are spread over machines by hash. Times and values change little, so 16 bytes shrink to about 1.4.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Take in, ask by range, summarise, delete by age | Changing values, joins, alerts | 1M/s, <100 ms for the last hour, 10× smaller |

## Numbers

| What | Working | Result |
|---|---|---|
| Values | 10M series ÷ 10 s | 1M/s |
| Plain | 1M × 16 bytes × 86,400 | ~1.4 TB a day |
| Compressed | 1.4 bytes each | ~120 GB a day, 3.6 TB for 30 days, ×3 copies |

## Why not a normal database?

- Almost only adding, nearly always at the end.
- Questions want a range and a summary, not one row.
- Deleting old rows one by one is as much work as writing them.

## API and data

- **Series:** name + labels, for example `cpu{host=a7, city=pune}`
- **Block:** 2 hours of all series of this machine: values in columns, index of labels, start and end
- **Label index:** `city=pune` → sorted list of series IDs. Several labels: cut the lists

## The two paths

**Write:** router by hash of the series → log → memory → after 2 h a block → merge → S3.

**Read:** labels → series IDs → which blocks and memory overlap the time? → unpack → summarise on each machine → join.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Blocks by time | One tree | Range = few blocks, delete = remove a file |
| Machines by series | Machines by time | "Now" would hit a single machine |
| Memory + log | Directly to files | Many small writes become one large one |

## Deep dive 1: compression

- **Times:** save the difference of the differences. Every 10 s → always 0 → 1 bit.
- **Values:** XOR with the one before. Equal → 1 bit, similar → only the changed bits.
- Works well for regular, calm data. Random numbers hardly shrink.

## Deep dive 2: older is coarser

- 10 s for 30 days, 5 min for 180 days, 1 h for 3 years.
- Keep min, max, sum and count. An average of averages is wrong if counts differ.
- p99 can't be calculated from p99s. Keep a histogram.

## Deep dive 3: too many series

- Number of series = product of all label values. 100 hosts × 50 paths × 10 codes = 50,000.
- `user_id` as a label: millions, each with memory and an index entry.
- Limits per customer, clear refusal, a report of the worst labels. Put such details in logs instead.

## What if it breaks?

| Failure | What happens |
|---|---|
| Machine | Two copies left. Log refills memory |
| Late values | Side area up to 1 h, then refused |
| Giant question | Limit on series and points, coarser data |
| S3 | Recent data is still there |

## Depth by level

- **Mid:** time blocks, log and memory, summaries.
- **Senior:** compression, coarser data, number of series.
- **Staff:** many customers, balance after growth, queries over blocks in S3, cost.

## Test yourself

> [!question]- What is lost if a machine dies before a block is written?
> Nothing with a log on disk and copies. If the log is flushed only each second, up to one second on this machine.

> [!question]- Why two hours per block?
> Long enough to compress well, short enough to fit in memory and to refill quickly.

> [!question]- How does this differ from the monitoring system?
> This is only its store. Collecting, rules and alerts sit around it.

> [!question]- How do you ask for 1 year on a 1,000-pixel chart?
> With about 1,000 points: hourly data, joined to 9-hour steps.

> [!question]- What does a query need most time for?
> Often finding and opening the many series, not adding up the values.
