---
title: Facebook News Feed
tags: [hld, case-study, social, feed, ranking, fan-out]
difficulty: medium
last_revised:
---

# Facebook News Feed

![[diagram-fb-news-feed.excalidraw]]

> [!summary] 30-second answer
> Fan-out workers put new post IDs into each friend's cached list ahead of time, except for pages with huge audiences, which are read on demand. When someone opens the app, the feed service gathers about 500 candidates, drops seen and blocked ones, scores the rest for this person, mixes authors and returns 20. If ranking is slow, it falls back to newest first.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Post, follow, ranked feed, like, comment | Ads, stories, model training | Feed <500 ms, new posts in seconds, 99.99% up, nothing lost |

**Compared with Instagram:** fan-out is the same idea. Here the extra depth is ranking and likes.

## Numbers

| What | Working | Result |
|---|---|---|
| Feed opens | 100M × 10 a day | ~12K/s, peak (3×) ~35K/s |
| Feed inserts | 20M posts × 200 friends | 4B/day, ~46K/s |
| Feed cache | 100M × 500 IDs × 8 B | 400 GB, a small Redis cluster |

These use an assumed 100M daily users. Say your assumption, then scale it.

## API and data

| Call | Notes |
|---|---|
| `POST /posts` | Visible to the author at once |
| `GET /feed?cursor=…` | Ranked, 20 at a time |
| `POST /posts/{id}/like` | Safe to repeat |

| Store | Holds | Split by |
|---|---|---|
| Cassandra | Posts | Author |
| Cassandra | Likes, comments | Post |
| PostgreSQL + cache | Users, follows | User |
| Redis | Feed lists, seen IDs, counters | User or post |

## The two paths

**Write:** save post → event → workers look up followers → add ID to each list, keep the newest 500.

**Read:** list + big pages → filter → score → mix → load post details → return.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Fan-out ahead of time | Query on open | Finding and sorting posts from hundreds of friends per open is slow |
| Pull for big pages | Push always | Millions of writes for one post, mostly for people who won't look |
| Rank on read | Rank on write | Freshness and mood change by the hour |
| Counters in batches | One update per like | Avoids fighting over a single row |

## Deep dive 1: ranking

1. **Gather** ~500 candidates cheaply.
2. **Light score** to cut 500 to 100: age, closeness, post type.
3. **Heavy score** on 100: a model predicts like, comment, share, hide. Combine with weights, and give *hide* a strong negative weight.
4. **Mix:** limit posts per author and vary types.

The features it needs (closeness, recent activity) are computed ahead and kept in a fast store. Time budget: ~100 ms, then fall back to newest first.

## Deep dive 2: scrolling without repeats

- Re-ranking for page 2 can show a post twice. **Save the ranked list for the visit** and let the cursor point into it.
- Keep recently seen IDs per person. A Bloom filter is enough, and a wrong "seen" only hides one post.
- New posts during the visit appear behind a "New posts" button, not by moving the page.

## Deep dive 3: likes and counts

- The truth is one row per `post + user`.
- Counts go through a stream, are added up each second, then written once.
- For a very hot post, split the counter into parts and add them on read.
- Comments: store by post, newest or top first, load by cursor.

## What if it breaks?

| Failure | What happens |
|---|---|
| Ranker | Newest first. People still get a feed |
| Feed cache node | Rebuild for active users, pull model until then |
| Fan-out delay | Author still sees their own post, merged in on read |
| Repeated event | Lists are sets of IDs, so nothing doubles |
| Follow graph slow | Use a cached copy. Being a minute old is fine |

## Depth by level

- **Mid:** why pull fails, fan-out, feed cache.
- **Senior:** mixed model, ranking stages, stable paging, counters.
- **Staff:** measuring feed quality, fallback order, privacy checks, cost of wasted fan-out.

## Test yourself

> [!question]- Why two scoring stages?
> The good model is slow. A cheap first pass means it runs on 100 posts, not 500.

> [!question]- Someone makes an old post private. What must happen?
> Check visibility when loading details, on every read. A cached ID never proves access.

> [!question]- Why cap the list at 500?
> Almost nobody scrolls that far, and it fixes memory per person. Past the end, switch to pull.

> [!question]- What if a person has no friends yet?
> Fill with popular posts in their language and area, plus people they may know.

> [!question]- How would you know ranking got worse?
> Compare groups of users: time spent, hides, reports, and return visits. Likes alone can mislead.
