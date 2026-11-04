---
title: Instagram
tags: [hld, case-study, social, media-upload, fan-out, cdn]
difficulty: medium
last_revised:
---

# Instagram

![[diagram-instagram.excalidraw]]

> [!summary] 30-second answer
> Phones upload media straight to object storage with a signed link, so our servers only handle small records. A new post becomes an event, and workers push its ID into followers' cached feeds. Celebrities are skipped and merged in when someone opens the app. Images come from a CDN, so a feed request returns only text and links.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Post photos and videos, follow, feed, like, comment, search | Messages, Reels, push alerts | Feed ~100 ms, media never lost, seconds of delay are fine |

## Numbers

| What | Working | Result |
|---|---|---|
| Posts | 100M a day | ~1,200/s |
| Feed opens | 500M × 10 a day | ~58K/s, peak (3×) ~175K/s |
| Photos | 80M × 1 MB | 80 TB/day |
| Videos | 20M × 10 MB | 200 TB/day |
| Post records | 36.5B a year × 500 B | ~18 TB/year |

Media is thousands of times bigger than the records about it. **Keep the two paths apart.**

## API and data

| Call | Notes |
|---|---|
| `POST /uploads` | Returns signed links, valid for a few minutes |
| `POST /posts` | Sent after the upload finishes |
| `GET /feed?cursor=…` | Posts with CDN links |
| `POST /posts/{id}/like` | Safe to repeat |

| Store | Holds |
|---|---|
| PostgreSQL, split by user | Users, posts, media records, follows |
| Cassandra | Likes, comments |
| Redis | Feed lists, hot posts, counts |
| S3 + CDN | Files |
| Elasticsearch | Names, hashtags |

Keep follows in both directions: "who follows me" for fan-out, "who I follow" for reading.

## The paths

**Post:** get link → upload to S3 → confirm → save post → event → workers add the ID to feeds.

**Media:** upload event → make sizes and video formats → ready on the CDN.

**Read:** cached IDs + recent celebrity posts → sort → load details in one batch → return.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Signed upload links | Upload through the API | 280 TB/day would need a huge server fleet just to copy bytes |
| Mixed push and pull | Only one of them | Push fails for celebrities, pull is slow for everyone else |
| Post IDs in feeds | Full posts | Small lists, and edits or deletes take effect on read |
| Resize in the background | Resize during upload | The author shouldn't wait |

## Deep dive 1: push or pull?

| | Push (on post) | Pull (on open) |
|---|---|---|
| Work happens | Once per follower | Once per account you follow |
| Opening the feed | One cache read | Many reads, then sort |
| Fails when | Author has millions of followers | Reader follows thousands |

**Rule:** push below a follower limit (say 100K), pull above it. Skip readers who haven't opened the app for weeks.

## Deep dive 2: upload that never half-fails

1. Large files go up in parts, so a lost connection resends one part.
2. The post stays `processing` until every file is checked and resized.
3. Files with no post after a day are deleted.
4. Media links use a new name per version, so the CDN can cache them for a year.

## Deep dive 3: likes on a viral post

- One row per `post + user` prevents double likes.
- Don't update one counter row thousands of times a second. Add up likes in memory or a stream, then write the total every second or so.
- An approximate count is fine. **Whether *you* liked it must be exact.**

## What if it breaks?

| Failure | What happens |
|---|---|
| Fan-out queue grows | Feeds are late. Add workers, serve active users first |
| Feed cache lost | Pull model as a fallback while it rebuilds |
| Resize fails | Retry, then show the original at reduced quality |
| Storage region down | Media is copied to a second region |

## Depth by level

- **Mid:** direct upload, CDN, feed cache.
- **Senior:** mixed fan-out with a limit, counters, multi-part upload.
- **Staff:** storage cost and cold tiers, multi-region, ranking and abuse.

## Test yourself

> [!question]- Why does the client confirm the upload instead of S3 telling us?
> Either works. A storage event is safer, because the app may close before confirming. Best is both, with the same action being safe to repeat.

> [!question]- Someone crosses the celebrity limit. What changes?
> New posts stop being pushed. Old ones stay in caches. Readers start pulling from them, and duplicates are removed by post ID.

> [!question]- You unfollow someone. Are their posts still in your cached feed?
> The IDs are, so filter on read against your current follows, or clean the list in the background.

> [!question]- Why cursor paging in the feed?
> New posts arrive at the top all the time. Page numbers would shift and show repeats.

> [!question]- What gets cheaper first at this scale?
> Media storage. Move old files to cold storage and use better compression.
