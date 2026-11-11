---
title: Google Search
tags: [hld, case-study, search, inverted-index, ranking, scatter-gather]
difficulty: hard
last_revised:
---

# Google Search

![[diagram-google-search.excalidraw]]

> [!summary] 30-second answer
> In the background, pages are crawled, scored and turned into an inverted index: for each word, the list of pages containing it. The index is split by page over thousands of shards. A search is cleaned up, checked against the cache, sent to all shards at once, and each returns its best few. These are merged, ranked again by a smarter model, and the top 10 get a preview text.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Keywords, ranked results, previews, fresh pages | Ads, images, personal results | <500 ms, 100K/s, 100B pages, 99.99% up |

## Numbers

| What | Working | Result |
|---|---|---|
| Index | 100B pages × ~3 KB | 300 TB |
| Shards | 100B ÷ 20M pages | 5,000 of ~60 GB each |
| Requests to shards | 60K/s after cache × 5,000 | 300M/s, so copies and fewer shards per search matter |

The last line is the real lesson: **asking every shard is expensive.** So put the best pages into a small first tier and stop there if results are good.

## Data

| What | Stored as |
|---|---|
| Inverted index | word → page numbers, positions, how often. Sorted and compressed |
| Page store | Text, for previews |
| Page facts | Length, language, age, link score, spam score |
| Result cache | Cleaned question → results |

## The two paths

**Search:** clean up → cache → all shards (best 100 each) → merge → smart ranking on ~1,000 → previews → answer.

**Index:** crawl → extract text → page scores → build shards → test → swap in.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Split by page | Split by word | All words of a page are together, so one shard can match "A and B" alone. Load is even |
| Two ranking steps | One strong model | It costs too much for millions of matches |
| Files that never change | Update in place | Fast, compressed, no locks. New pages go to a small extra index |
| Tiers by quality | One flat index | Most searches end in the small first tier |

## Deep dive 1: matching words

- Each list is sorted by page number, so two lists are compared by walking along both.
- **Skip pointers** jump over blocks that can't match. Start with the rarest word.
- Store differences between numbers: `12, 57, 301` becomes `12, 45, 244`. Small numbers need few bytes.
- Positions allow exact phrases and reward words that are close together.

## Deep dive 2: ranking

1. **On the shard:** a simple text score (BM25): rare words count more, repeats count less and less, long pages are toned down. Plus the page's own quality.
2. **After merging:** a learned model with many signals: words in the title, links, freshness, what people chose before.

**PageRank:** a page is important if important pages link to it. Calculated over all links in rounds until the values settle.

## Deep dive 3: staying under 500 ms

- **The slowest shard decides.** With 5,000 shards there is always a slow one.
- Send a second request to a copy after ~50 ms, take the first answer.
- Set a deadline and answer with what is there.
- Cache in layers: whole results, word lists in memory, page facts.

## Fresh results

- Big index: rebuilt in parts, over days.
- Small index in memory: pages of the last hours. Ask both, merge.
- Changed or deleted pages: mark the old entry as removed until the next build.

## What if it breaks?

| Failure | What happens |
|---|---|
| Shard copy | Others answer |
| All copies of a shard | Result without 0.02% of pages |
| Bad index | Test questions catch it, the old version returns |
| Cache lost | Load jumps by about two thirds. Keep spare capacity, let similar requests share one lookup |

## Depth by level

- **Mid:** crawl, inverted index, shards, merge.
- **Senior:** split by page vs word, two-step ranking, slow shards, cache.
- **Staff:** tiers and cost, measuring quality, spam, freshness.

## Test yourself

> [!question]- Why not split by word?
> "pancake" and "recipe" would be on different machines, and long lists would travel over the network. Common words would overload one machine.

> [!question]- Each shard returns its best 10. Is the merged top 10 right?
> By the simple score yes. For the second ranking you need more, so ask for about 100.

> [!question]- Why does the rarest word come first?
> Its list is shortest, so few candidates remain to check.

> [!question]- What makes the preview text expensive?
> It reads the page and finds the best passage. So do it for the final 10 only.

> [!question]- How do you know a ranking change is better?
> Judges rate results for fixed questions, then a test on a small share of users.
