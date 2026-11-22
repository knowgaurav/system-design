---
title: Spotify
tags: [hld, case-study, extras, streaming, cdn, recommendation, event-pipeline]
difficulty: medium
last_revised:
---

# Spotify

![[diagram-spotify.excalidraw]]

> [!summary] 30-second answer
> Songs are small and never change, so they live on the CDN and on the phone, cut into pieces. The play service only checks rights and gives out links and a key. The next song is loaded before the current one ends. Every play is an event with its own ID, stored for ever: it pays the artists and feeds the weekly suggestions, which are calculated at night.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Play, search, playlists, suggestions, offline | Podcasts, video, lyrics | <200 ms to start, no gaps, 99.99% up, exact counting |

## Numbers

| What | Working | Result |
|---|---|---|
| Library | 100M songs × 15 MB in all sizes | 1.5 PB, small for a video company |
| Song starts | 200M × 25 = 5B a day | ~58K/s on average |
| Traffic | 50M listening × 160 kbps | 8 Tbps |

## API and data

- `POST /play` → signed links to pieces, key
- `GET /search?q=`, `PATCH /playlists/{id}` with the version it is based on
- PostgreSQL: songs, albums, artists, rights per country
- Cassandra: playlists, library. S3: music and all events

## The two paths

**Play:** on the phone? → otherwise rights and links → first piece from the CDN → play → load the rest and the next song.

**Count:** event from the app → Kafka → archive → payments and taste.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Phone + CDN | Own servers for every play | Unchanging files, the same songs again and again |
| Suggestions made at night | On opening | One lookup instead of a search in billions of plays |
| Single events kept | Counters | Payments must be checked and recalculated later |

## Deep dive 1: suggestions

1. **People:** who saves the same songs together? Turn people and songs into vectors, find near ones.
2. **Sound:** speed, mood, voice. Solves the problem of new songs without plays.
3. **Text:** playlist names and articles say what a song is for.
4. Leave out known and skipped songs, limit each artist, order by flow.

Signals: saved and repeated count a lot, skipped in the first 30 seconds counts against.

## Deep dive 2: counting plays

- Common rule: a play counts from 30 seconds.
- Offline plays are stored on the phone and sent later, with their real time. So close the month with a delay.
- `event_id` removes doubles. Bot patterns are removed before paying.
- The number shown under a song may be a bit old. The payment may not be wrong.

## Deep dive 3: playlists together

- Send changes ("move 5 after 9"), not the whole list.
- Based on an old version → `409`, reload, repeat. Or merge simple additions automatically.
- Playlists followed by millions: cache, and tell the apps only "there is a new version".

## What if it breaks?

| Failure | What happens |
|---|---|
| Play service | Saved songs and the running list still play |
| CDN | Second provider |
| Suggestions | Last week's list stays |
| Kafka | The phone keeps events and sends them later |

## Depth by level

- **Mid:** catalogue, storage, CDN, playlists.
- **Senior:** quick start, offline, event pipeline.
- **Staff:** exact payments, release at midnight, rights per country, storage cost.

## Test yourself

> [!question]- Why is changing quality in a song less important than for video?
> 160 kbps is about 3% of an HD video. Most networks manage it, and a large buffer is cheap.

> [!question]- How does playing on two devices get stopped?
> One "active player" record per account. A new device takes it over and the old one gets a signal.

> [!question]- Someone cancels while offline. What happens to the songs?
> The key ends after 30 days at the latest. Without it the files are useless.

> [!question]- Why is the search simpler than Google's?
> Only 100M short records. An index with typing errors and popularity is enough.

> [!question]- Which part would you never cut to save money?
> The raw play events. Everything else can be calculated again from them.
