---
title: YouTube
tags: [hld, case-study, video, transcoding, adaptive-streaming, cdn]
difficulty: medium
last_revised:
---

# YouTube

![[diagram-youtube.excalidraw]]

> [!summary] 30-second answer
> Creators upload the file in parts straight to storage. A queue splits it into short pieces, and many machines encode each piece in several sizes at once. The result is a playlist plus thousands of tiny files on a CDN. The player measures its network and picks the size of the next piece, so quality changes instead of the video stopping.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Upload, watch, search, like, comment, view counts | Live, recommendations, ads | Starts <2 s, rarely buffers, resumable uploads |

## Numbers

| What | Working | Result |
|---|---|---|
| Raw uploads | 100K × 500 MB | 50 TB/day |
| Views | 10M users × 5 | 50M/day, ~580/s, peak (3×) ~1,700/s |
| Data sent | 50M × ~50 MB | ~2.5 PB/day |

Requests per second are low. **Bytes are the problem, on the way in and even more on the way out.**

## API and data

| Call | Notes |
|---|---|
| `POST /videos` | Creates a record, returns signed links for the parts |
| `POST /videos/{id}/complete` | Starts processing |
| `GET /videos/{id}` | Details + playlist link |
| `GET /search?q=…` | From a search index |

- PostgreSQL: videos and their status `uploaded → processing → ready / failed`
- S3: raw file, pieces, thumbnails, playlists
- Elasticsearch: title, description, tags

## The two paths

**Upload:** links → parts to S3 → split → encode pieces in parallel → save → playlist → mark ready.

**Watch:** details + playlist → player asks the CDN for piece after piece → CDN asks storage only on a miss.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Pieces of a few seconds | One file | Parallel encoding, quality switching, cheap retries, easy caching |
| CDN | Our own servers | Distance and volume |
| Queue + workers | Encode in the request | Minutes of CPU, arriving in bursts |
| Fewer sizes for rarely watched videos | Every size for all | A long tail of videos gets almost no views |

## Deep dive 1: processing pipeline

- It is a graph of steps: check → split → encode (video, audio, thumbnails in parallel) → join → publish.
- Every step can be repeated safely: output goes to a fixed name, so a retry overwrites itself.
- **Split at key frames.** A key frame is a full picture. Cutting elsewhere breaks the start of a piece.
- Publish low quality first, add the rest as they finish.
- Use cheap machines that can be taken away at any time. Pieces are short, so little work is lost.

## Deep dive 2: adaptive playback

- The playlist lists each quality and its pieces (HLS or DASH).
- The player decides, not the server. It looks at download speed and how much video is stored ahead.
- Short pieces adapt faster. Longer ones compress better and need fewer requests. 4 to 6 seconds is a common middle.

## Deep dive 3: cost and view counts

- **Cost:** keep popular videos on the CDN, fetch the rest from cheaper regional servers. Newer codecs (VP9, AV1) shrink files but cost more CPU, so use them for popular videos.
- **Views:** send events to a stream, remove repeats per viewer in a time window, add up in batches. Show a fast estimate, correct it later after removing fakes.

## What if it breaks?

| Failure | What happens |
|---|---|
| Encoder | Piece returns to the queue |
| File can't be read | Goes to a failed list after 3 tries, creator is told |
| Sudden hit video | CDN joins identical requests, so storage sees one |
| CDN | Playlist lists a second one |
| Database primary | Watching continues from cache and copies, uploads pause briefly |

## Depth by level

- **Mid:** direct upload, queue, several sizes, CDN.
- **Senior:** parallel pieces, adaptive logic, retries, hot videos.
- **Staff:** cost per view, codec choices, copyright checks, multi-region.

## Test yourself

> [!question]- Why does the player choose quality, not the server?
> Only the player knows its real network speed and how much video it has stored.

> [!question]- What makes splitting before encoding worth it?
> A one-hour video becomes hundreds of small jobs that run together, and one failure repeats seconds of work.

> [!question]- Status says ready but some viewers get 404 on a piece. Why?
> The playlist was published before every piece was stored. Publish it last.

> [!question]- Why not cache every video on the CDN?
> Most are watched rarely. They would push popular ones out and cost money for nothing.

> [!question]- How do you keep a private video private on a CDN?
> Short-lived signed links or cookies that the CDN checks at the edge.
