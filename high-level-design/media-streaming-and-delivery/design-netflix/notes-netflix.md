---
title: Netflix
tags: [hld, case-study, video, cdn, adaptive-streaming, availability]
difficulty: medium
last_revised:
---

# Netflix

![[diagram-netflix.excalidraw]]

> [!summary] 30-second answer
> The catalogue is small and known days ahead, so files are encoded in advance and copied overnight to boxes inside internet providers. Pressing play is a short call to check plan, country and licence, which returns a list of nearby boxes. After that the player streams straight from a box. Watch progress is a flood of tiny writes, handled separately.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Browse, search, play, resume, profiles | Uploads by users, live, model training | Start in 2–3 s, 10M streams, 99.99% up |

**Difference from YouTube:** few titles, huge audience each, no surprise uploads. So push content ahead of time.

## Numbers

| What | Working | Result |
|---|---|---|
| Video out | 10M × 5 Mbps | 50 **Tb**ps |
| Progress saves | 10M ÷ 30 s | ~330K/s |
| Library | 15,000 titles × 45 min | 11,250 hours, under 1 PB in all versions |

Check the units: 10⁷ × 5×10⁶ = 5×10¹³ bits, which is tera, not peta.

## API and data

| Call | Notes |
|---|---|
| `GET /home` | Rows built ahead per profile |
| `POST /play` | Checks, licence, ranked server list |
| `PUT /progress` | Every 30 s and on pause |

| Store | Holds |
|---|---|
| PostgreSQL | Accounts, plans, titles, rights by country |
| Cassandra | Progress, history |
| Redis-like cache | Home rows, title details |
| S3 | All encoded versions |
| Elasticsearch | Search |

## The three paths

**Prepare:** studio file → encode → origin → predict demand → copy to boxes overnight.

**Play:** press play → allowed? → licence + server list → stream from the box.

**Remember:** progress → Kafka → Cassandra → "Continue watching".

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Own boxes in providers' networks | Only a rented CDN | At this volume it is cheaper, and the last stretch is shorter |
| Push content ahead | Pull on first view | Demand is predictable, and evenings are busy enough |
| Encode per scene | Fixed rate per size | Same look for fewer bits |
| Control in the cloud, video on boxes | All in one place | Each scales and fails on its own |

## Deep dive 1: choosing a server

- Rank by: has the title, network distance, health, load.
- Return several. The player tests them and moves by itself, with no call to us.
- New releases go everywhere. Rare titles stay in a few larger sites.

## Deep dive 2: staying up

- **Several regions, all active.** Each can take over another's users. Data is copied between them.
- **Every feature has a fallback:** personal rows → popular rows; search down → browsing still works.
- **Circuit breakers:** stop calling a sick service, return the fallback at once.
- **Practise failure:** switch off servers on purpose during work hours.
- Playing films matters most. Everything else may degrade.

## Deep dive 3: progress and licences

- Save every 30 s, on pause and on stop. Losing one save costs 30 seconds.
- Two devices at once: the later time wins, which is right for one viewer.
- Licence keys arrive separately from the video. Boxes hold only encrypted files, so a stolen box is useless.
- Stream limits: a counter per account, refreshed by a heartbeat and expiring by itself.

## What if it breaks?

| Failure | What happens |
|---|---|
| Box | Next in the list, often without the viewer noticing |
| Region | Traffic shifts, data already there |
| Home rows | Popular rows for all |
| Progress | Kept on the device and sent later |
| Licence service | Current films continue, new ones wait |

## Depth by level

- **Mid:** encode, CDN, adaptive playback, progress.
- **Senior:** push model, server choice, fallbacks, write load.
- **Staff:** cost of own CDN, moving regions, testing failure, launch-day load.

## Test yourself

> [!question]- Why can Netflix push content when YouTube can't?
> 15,000 titles with predictable demand, against millions of uploads that mostly get few views.

> [!question]- The API goes down. What happens to people watching?
> Nothing for a while. They have the playlist, the key and direct access to boxes.

> [!question]- Why encode per scene?
> A still conversation needs far fewer bits than an explosion at the same quality.

> [!question]- Where should "is this allowed in this country" be checked?
> At play time on the server, and again when issuing the licence. Hiding it on the home page is not protection.

> [!question]- A big release drops at midnight. What do you prepare?
> Copy it to every box days ahead, warm caches, add capacity early, spread retries with random delays.
