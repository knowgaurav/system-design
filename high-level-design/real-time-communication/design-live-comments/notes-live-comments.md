---
title: Live Comments
tags: [hld, case-study, real-time, sse, pub-sub, fan-out]
difficulty: medium
last_revised:
---

# Live Comments

![[diagram-live-comments.excalidraw]]

> [!summary] 30-second answer
> Posting is an ordinary write: check, save to Cassandra, publish to that video's channel. Realtime servers subscribe only to the videos their viewers are watching and push comments down an open SSE stream. For huge videos they send one batch a second and show only a sample, because no one can read a thousand comments a second.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Post, watch live, load recent on join, scroll back | Video itself, login, replies, reactions | ~1 s to screen, 20M viewers, 1M on one video, no accepted comment lost |

## Numbers

| What | Working | Result |
|---|---|---|
| Realtime servers | 20M ÷ 100K connections each | 200 |
| Polling instead | 20M viewers × 1 request/s | 20M/s, mostly empty answers |
| Busy video, one by one | 1,000 comments/s × 1M viewers | 1B sends/s |
| Same video, batched | 1M viewers × 1 batch/s | 1M sends/s |

**The write side is easy. One write turning into a million sends is the problem.**

## API and data

| Call | Notes |
|---|---|
| `POST /videos/{id}/comments` | `201`, or `429` if posting too fast |
| `GET /videos/{id}/comments?before=…` | Older comments, by cursor |
| `GET /videos/{id}/stream` | Stays open. `Last-Event-ID` resumes after a drop |

- `comments` in Cassandra: partition `video_id + bucket`, sorted by `comment_id`, newest first. The display name is copied in, so reading needs no lookup.
- `comment_id`: time + machine + counter in 64 bits. Sortable, and made without a shared counter.

## The three paths

**Post:** balancer → Comment service (login, length, rate limit) → save → publish.

**Watch:** channel → realtime servers with viewers of that video → batch → stream.

**Join:** open the stream → load recent from cache → drop duplicates by ID.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Push | Polling | Polling cost depends on viewers, even when nobody comments |
| SSE | WebSocket | Data flows one way. Plain HTTP, with reconnect and resume built in |
| One channel per video | Every comment to every server | Most servers have no viewer for most videos |
| Redis Pub/Sub | Kafka | We want speed, not storage. The database already keeps the comments |
| Cassandra | PostgreSQL | Heavy writes, simple "newest in this video" reads |

## Deep dive 1: a million viewers

1. **Batch:** hold comments for up to a second and send them together. Costs up to a second of delay.
2. **Sample:** above a readable rate, pick some. Always show a viewer their own comment, plus the host's and moderators'.
3. **Spread:** 1M viewers at 100K each means only ~10 servers need this channel, so Pub/Sub does little work. The realtime servers carry the load.

## Deep dive 2: no gaps

- **Joining:** load first and then subscribe, and you miss whatever arrives between the two. So subscribe first, load second, remove duplicates by ID.
- **Dropped connection:** the browser sends the last ID it saw. The server loads newer comments, then goes back to live.
- **Long gap:** don't replay ten minutes of comments. Load the latest page instead.
- **Sampling and resume don't mix perfectly.** That is fine: live comments are a feeling, not a record. Scrolling back shows everything.

## Deep dive 3: hot partition

A viral video sends all writes to one partition. Add a bucket, either by time or by a small hash. Reading the newest page may then touch a few buckets, which the recent-comments cache hides.

## What if it breaks?

| Failure | What happens |
|---|---|
| Realtime server | Browsers reconnect elsewhere and resume from the last ID |
| Redis Pub/Sub | Comments keep saving. Viewers catch up from the database |
| Crash between save and publish | Comment appears on reload, not live. Acceptable |
| Mass reconnect | Random retry delay, and serve joins from cache |
| Idle proxy timeout | Send a keep-alive line every 15 to 30 s |

## Depth by level

- **Mid:** push instead of polling, save and publish, paging.
- **Senior:** channel per video, join gap, resume, batching with numbers.
- **Staff:** sampling policy, moderation before fan-out, multi-region viewers, cost of idle connections.

## Test yourself

> [!question]- Why is losing a Pub/Sub message acceptable here?
> The comment is already in the database. A viewer who missed it still sees it on reload or scroll back.

> [!question]- When would you switch from SSE to WebSocket?
> When viewers also send a lot over the same connection, such as constant reactions or typing.

> [!question]- Why not send all viewers of a video to one server?
> One video can have 1M viewers, more than a server can hold, and its failure would cut everyone off.

> [!question]- What does batching cost, and what does it save?
> It adds up to one second of delay. For 1,000 comments a second it cuts sends by 1,000×.

> [!question]- Where would you add moderation?
> Before publish. Once a comment is on a million screens, removing it needs another fan-out.
