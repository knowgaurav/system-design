---
title: TikTok
tags: [hld, case-study, extras, video, recommendation, feed, stream-processing]
difficulty: hard
last_revised:
---

# TikTok

![[diagram-tiktok.excalidraw]]

> [!summary] 30-second answer
> Two loops. Delivery: short videos in several sizes on a CDN, and the app always loads the next three ahead. Learning: every second watched goes into a stream, which updates a taste store within minutes. For each request about 500 candidates are gathered, scored by a model, mixed, and 10 are returned, one of them as an experiment.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Upload, personal feed, likes, comments, follow | Live, messages, editor | Instant next video, learns in minutes, good on mobile |

## Numbers

| What | Working | Result |
|---|---|---|
| Views | 100M × 100 | 10B/day, peak ~350K/s |
| Traffic | 10B × 5 MB | 50 PB/day, ~4.6 Tbps on average |
| Feed calls | 10B ÷ 10 per call | 1B/day, peak ~35K/s |

## API and data

- `GET /feed` → 10 videos with links. The app asks again at the sixth
- `POST /events` → watched time, skipped, liked, in bundles
- Videos: S3 + CDN. Records: split by video. Taste: fast key-value store. Raw events: archive for training

## The two loops

**Watch:** feed → load 3 ahead → play → events.

**Learn:** events → stream → taste of the person, success of the video → next ranking. Models are trained on the archive every day.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Watch time as the main signal | Likes | Everybody gives it, with every video |
| Candidates, then ranking | Rank everything | 100M videos can't be scored per request |
| Prepare the next videos | Load on demand | No waiting on a swipe |
| Low quality for the first seconds | Full at once | Many are skipped early |

## Deep dive 1: recommendation

1. **Gather** from several sources: similar to liked ones (nearest neighbours of vectors), followed people, popular nearby, new.
2. **Score:** chance to finish, repeat, like, share, minus chance to hide. Add with weights.
3. **Mix:** topics, people, no repeats (Bloom filter of seen videos).
4. **Explore:** some places for new videos and new topics.

**New video:** 300 test views, then 3,000, then more, if people stay. **New person:** popular mix, and learn from the first ten swipes.

## Deep dive 2: fast on mobile

- Load only the first 2–3 seconds of the next videos.
- Cancel at once if someone swipes on.
- Choose the size by network. On expensive data load less ahead.
- The CDN holds popular videos, others come from a regional store.

## Deep dive 3: counters

- Views and likes as events, added up per second, written as totals.
- "Did I like it?" is exact and per person. The count may be old.
- Count a view only after a minimum time, once per person and hour.

## What if it breaks?

| Failure | What happens |
|---|---|
| Ranking | Ready popular lists per region |
| Event stream | Watching goes on, taste stays as it was |
| CDN region | Another one, lower quality |
| Bad video grows fast | Speed limit until checked by people |

## Depth by level

- **Mid:** upload, CDN, simple feed, counters.
- **Senior:** candidates and ranking, loading ahead, event stream.
- **Staff:** exploration, effects on people, moderation, traffic cost.

## Test yourself

> [!question]- Why ask for the next page at video 6 of 10?
> There is time for ranking, and the newest reactions can still be used.

> [!question]- Why not prepare 100 videos per person at night?
> The taste changes within one visit, and most people would never see them.

> [!question]- What is the danger of using only watch time?
> Shocking content also holds people. So add hides, reports and variety.

> [!question]- How do you avoid repeats?
> A Bloom filter of seen IDs. A wrong hit only leaves out one video.

> [!question]- What saves the most money?
> Fewer bytes: better compression, less loaded ahead, smaller sizes for skippers.
