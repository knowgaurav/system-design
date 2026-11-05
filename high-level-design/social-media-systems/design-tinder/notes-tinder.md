---
title: Tinder
tags: [hld, case-study, social, geospatial, matching, write-heavy]
difficulty: medium
last_revised:
---

# Tinder

![[diagram-tinder.excalidraw]]

> [!summary] 30-second answer
> Discovery: index people by map cell, look in my cell and the ones around it, drop people already swiped, rank, and keep a ready deck. Matching: on a like, always write mine first and then check for theirs. That order guarantees that two people liking each other at the same moment still match. A unique pair key stops a double match.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Profile, nearby people, swipe, match, chat | Payments, video, fraud | <200 ms, no missed match, nobody shown twice |

## Numbers

| What | Working | Result |
|---|---|---|
| Swipes | 10M users × 100 | 1B/day, ~12K/s, peak (3×) ~35K/s |
| Swipe rows | 1B × 100 B | 100 GB/day |
| Photos | 50M accounts × 5 × 500 KB | 125 TB |

Unusual for a social app: **swipes are writes, and there are more of them than page loads.**

## API and data

| Call | Notes |
|---|---|
| `GET /people` | Next 20 from the ready deck |
| `POST /swipes` | Returns `match: true` or `false` straight away |
| WebSocket `/chat` | Only for matched pairs |

| Store | Holds |
|---|---|
| PostgreSQL | Profiles, preferences, matches (`low_id + high_id` unique) |
| Cassandra | Swipes by user, chat messages |
| Redis | Recent likes, ready decks |
| Geo index (Redis or Elasticsearch) | Who is in which map cell |
| S3 + CDN | Photos |

## The two paths

**Discover:** location → nearby cells → fits both people's preferences → not yet swiped → rank → deck of 200.

**Swipe:** save → write like → check reverse like → create match → tell both.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Write then read | Read then write | Reading first can miss a match when both act together |
| Map cells | Distance to every user | Small candidate set |
| Cassandra for swipes | PostgreSQL | Very many simple writes, one lookup pattern |
| Ready decks | Search on every swipe | Hides search time completely |
| Redis check for likes | Database only | The match screen must feel instant |

## Deep dive 1: never miss a match

| Order | Both swipe together | Result |
|---|---|---|
| Read, then write | Both read "nothing", both write | **Match lost** |
| Write, then read | Both write, both then read | At least one sees it, maybe both |

If both see it, both try to insert the match. The unique key `low_id + high_id` lets one win.

Two conditions for this to hold: the like must be on a store where a read sees the latest write (the same Redis primary, or quorum reads in Cassandra), and the two likes for a pair should live together. Use the sorted pair as the key, and one small script can do both steps at once.

## Deep dive 2: finding people nearby

- **Geohash:** a short text for a map square. Five letters is about 5 km across. A shared start means close by.
- **Edge problem:** two people metres apart can be in different squares, so always search the 8 around too.
- **Uneven cities:** fixed squares are packed in Mumbai and empty in a desert. A quadtree or S2 cells adapt their size.
- **Moving:** update a location only after it changes by, say, a few hundred metres.
- **Privacy:** never send exact distance or position. Round it, or three readings could locate someone.

## Deep dive 3: the deck

- Prepare ~200 people per active user, refill in the background when 50 are left.
- Rank by distance, recent activity, and how likely both sides are to like.
- Put people who already liked you near the front. It raises matches at no cost.
- Re-check before showing: account still active, still in range, not blocked.

## What if it breaks?

| Failure | What happens |
|---|---|
| Likes cache | Check the swipe log. A repair job re-scans recent likes for missed pairs |
| Geo index | Serve the current deck, refill later |
| Alert not delivered | The match row exists, and shows on next open |
| Repeated swipe | Same key, no change |

## Depth by level

- **Mid:** geo search, swipe storage, match check.
- **Senior:** the race and its fix, cell edges, decks, Bloom filter.
- **Staff:** location privacy, fairness of ranking, moving between regions, abuse.

## Test yourself

> [!question]- Why sort the two IDs in a match key?
> So Maya–Leo and Leo–Maya give the same key, and the database blocks the second.

> [!question]- What does a Bloom filter get wrong, and is that OK?
> It may say "seen" for someone new, so that person is skipped. It never shows someone twice, which is the promise we made.

> [!question]- Someone flies to another city. What must change?
> New location, throw the deck away, build a new one from the new cells.

> [!question]- Should a pass be stored forever?
> Not necessarily. Expiring passes after a few months gives small towns people to show again.

> [!question]- Why not do matching in a nightly job?
> The moment of matching is the product. It has to appear on the swipe.
