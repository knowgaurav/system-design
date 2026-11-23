---
title: Twitch
tags: [hld, case-study, extras, live-streaming, hls, cdn, chat, fan-out]
difficulty: hard
last_revised:
---

# Twitch

![[diagram-twitch.excalidraw]]

> [!summary] 30-second answer
> The streamer sends one signal to a nearby entry server. Encoders make several sizes live, cut into 2-second pieces. A CDN in two layers carries them to the viewers. The delay of a few seconds comes mostly from piece length and buffer. Chat is a separate system: gateways, Pub/Sub, and lines sent in groups, some dropped if nobody could read them anyway.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Live, qualities, chat, recordings, channels | Payments, suggestions | 2–5 s behind, 500K viewers per stream, chat ~1 s |

## Numbers

| What | Working | Result |
|---|---|---|
| Traffic | 5M viewers × 4 Mbps | 20 Tbps |
| Chat, worst channel | 1,000 lines/s × 500K | 500M pushes/s, so never one by one |
| New pieces | 100K streams, one per 2 s and size | ~50K pieces/s for one size |

## Which protocol where?

| Way | Protocol | Why |
|---|---|---|
| Streamer → us | RTMP or SRT | Supported by all programs. SRT handles loss better |
| Us → viewers | HLS / DASH | Files over HTTP, any CDN |
| Under 1 s | WebRTC | Special events, costly |

## API and data

- Secret stream key per channel. `GET /live/{channel}` → playlist, renewed every 2 s
- Redis: who is live, viewers. Database: channels, followers. S3: pieces

## The paths

**Video:** entry → encode → pieces → CDN → player. The same pieces are kept for watching later.

**Chat:** gateway → filter (ban, speed, words) → Pub/Sub → all gateways of the channel → viewers.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Files over HTTP | WebRTC for all | Scale and price. A few seconds are fine |
| Several sizes only for channels with viewers | Everyone | Encoding is the most expensive computing here |
| Two CDN layers | One | The origin gets one request per piece and region |

## Deep dive 1: delay

- Entry 0.3 s + encoding 0.7 s + piece 2 s + buffer 2 s = 5 s.
- Shorter pieces: less delay, but more requests and worse compression.
- Low-latency HLS sends parts of a piece while it is being made: about 2 s.

## Deep dive 2: chat for 500,000

- Split the viewers of a channel over many gateways. Each gets the lines once.
- Collect for 0.5 s, send as one packet.
- Over ~20 lines a second show a sample. Always show own lines and those of moderators.
- Slow mode and followers-only reduce the input.
- Viewer count: gateways report totals every few seconds, add them up.

## Deep dive 3: a star goes live

- One million people come within a minute.
- CDN: many requests for the same piece become one. Pages from a cache.
- "Is live" messages are sent spread over some minutes.
- Encoders and gateways are kept in reserve for known large channels.

## What if it breaks?

| Failure | What happens |
|---|---|
| Entry server | Streaming program reconnects elsewhere |
| Encoder | Another one starts at the next full picture |
| CDN region | Player switches to a second CDN |
| Chat | Video goes on without it |

## Depth by level

- **Mid:** entry, encoder, CDN, chat apart.
- **Senior:** delay, hot channels, grouping, protocols.
- **Staff:** encoding cost, worldwide entry, copyright checks live.

## Test yourself

> [!question]- Why does a piece have to start with a full picture?
> The player may join or change quality there. Later pictures only describe changes.

> [!question]- How is this different from YouTube?
> No time to prepare: encoding must be faster than playing, and nothing is on the CDN beforehand.

> [!question]- How is it different from Zoom?
> One speaks, many watch, seconds are fine. So files and CDN instead of UDP and forwarding.

> [!question]- Chat reacts before the viewer sees the scene. Why?
> Chat takes 1 s, video 5 s, and each viewer has another delay.

> [!question]- How does a recording appear right after the stream?
> The pieces are already there. Only a complete playlist is written.
