---
title: News Aggregator
tags: [hld, case-study, extras, ingestion, deduplication, ranking, feed]
difficulty: medium
last_revised:
---

# News Aggregator

![[diagram-news-aggregator.excalidraw]]

> [!summary] 30-second answer
> Collectors visit 50,000 sources, each as often as it usually publishes. Every article gets compared with those of the last two days and joins a story. Stories are scored by size, freshness and trust, and kept in sorted lists per topic. A feed mixes the lists of my interests when I open it. Many sources reporting the same within minutes means breaking news.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Collect, group, feed by interest, alerts, search | Writing, comments | New in 5 min, feed <300 ms, 10× on big days |

## Numbers

| What | Working | Result |
|---|---|---|
| Articles | 1M a day | ~12/s: easy to store, the comparison is the work |
| Feeds | 20M × 10 | ~2,300/s, 23,000/s on big news |
| Comparing | 2M articles of 48 hours | Needs an index, not a loop |

## API and data

- `GET /feed?topics=&cursor=`, `GET /stories/{id}`, `GET /search?q=`
- Articles: clean link (unique), source, title, time, short text, fingerprint
- Stories: main article, all articles, topics, places, score
- Redis: sorted story IDs per topic and region

## The two paths

**Collect:** visit → new? → Kafka → clean → which story? → score → lists.

**Read:** front page from the CDN. Personal feed: topics → lists → mix → details → page.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Stories | A list of articles | 40 times the same news is useless |
| Mix on reading | Ready feed per person | News changes faster than most people look |
| Visit by habit | All each minute | 50,000 visits a minute for nothing |

## Deep dive 1: same story?

| Step | Finds | Cost |
|---|---|---|
| Clean link | The same page | Nothing |
| SimHash | Nearly the same text | Very small |
| Meaning vectors | Another text about the same event | Medium |

- Compare only with the last 48 hours, by an index for near vectors.
- Also check time, places and names, or two different elections become one.
- Groups can be wrong: allow splitting and joining later.

## Deep dive 2: score

`score = (sources × trust + clicks) ÷ (age in hours + 2)^1.5`

- The age makes room for new things.
- In the feed: no three stories of one topic in a row, and one or two from outside my interests.
- Be able to say why something is shown.

## Deep dive 3: breaking news

- Signal: number of independent sources in 10 minutes, compared with normal.
- Ten copies of one agency text are **one** source.
- Alert once per story, only to people with the topic or place, in portions.
- On big events: same front page for all, cached for 30 seconds.

## What if it breaks?

| Failure | What happens |
|---|---|
| Source changes its page | Too few articles arrive → alarm, others cover it |
| Story finder is behind | Show articles alone, group them later |
| Personal part fails | Front page for all |
| False report | Trust weights, mark as unconfirmed |

## Depth by level

- **Mid:** collect, store, lists, feed.
- **Senior:** grouping, scoring, load on big days.
- **Staff:** trust and balance, privacy of reading habits, contracts with publishers.

## Test yourself

> [!question]- Why does a small blog get visited less often?
> It publishes once a week. The interval follows its history, and a push signal is even better.

> [!question]- The title changes after an hour. New article?
> No, same clean link. Save the new version and check the story again.

> [!question]- Why isn't the feed simply the most clicked?
> Then loud titles win and new stories never get a chance.

> [!question]- What do you store about a reader?
> Topics with weights, not a list of everything for ever. Reading habits show opinions.

> [!question]- How do you show pictures quickly?
> Small copies on our CDN, if the publisher allows it.
