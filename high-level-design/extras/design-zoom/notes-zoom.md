---
title: Zoom
tags: [hld, case-study, extras, real-time, webrtc, sfu, udp]
difficulty: hard
last_revised:
---

# Zoom

![[diagram-zoom.excalidraw]]

> [!summary] 30-second answer
> Two separate worlds. Signals (join, mute, chat) go over WebSocket. Picture and sound go over UDP through a media server that only forwards, called an SFU. Each person uploads once, in three sizes, and the server picks the right size for each receiver. Far-away groups get their own server, and servers exchange each picture once.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Meetings, picture, sound, screen, chat, recording | Webinars >10K, subtitles, phone | <200 ms delay, weak networks, 1,000 people |

## Numbers

| What | Working | Result |
|---|---|---|
| Without a server | 9 × 1.5 Mbps upload each | 13.5 Mbps, too much for most homes |
| With forwarding | 1 upload | 1.5 Mbps, a bit more with three sizes |
| All meetings | 10M people × 3 Mbps | ~30 Tbps |

**Late is the same as lost.** This one sentence explains most decisions.

## Data and connections

- PostgreSQL: meetings, participants, settings. Redis: who is in which meeting on which server
- WebSocket: signals. UDP (WebRTC): media, encrypted
- Finding a way through home routers: STUN says "this is your outside address", TURN relays if a direct way is impossible

## Joining

rights → server near the first person → exchange formats → open media path → send three sizes → receive others.

## Decisions to defend

| | Mesh | SFU | MCU |
|---|---|---|---|
| Upload per person | n − 1 | 1 | 1 |
| Work on the server | None | Forwarding | Decoding and drawing |
| Added delay | None | Small | Larger |
| Good for | 2–4 people | **Most meetings** | Phones, old devices |

For two people a direct connection is best.

## Deep dive 1: weak networks

- **Simulcast:** the sender makes three sizes. The server switches per receiver, always at a full frame.
- Loss: for sound send a little extra (FEC). For pictures ask again only if there is time.
- **Jitter buffer:** hold packets for 20–60 ms to even out the arrival. Larger is smoother, but adds delay.
- Order when giving up: picture quality → pictures → screen → sound last.

## Deep dive 2: large meetings

- Nobody sees 1,000 pictures. Send the visible ones and the 3 loudest voices.
- One server serves some hundred people. Then several, connected as a tree.
- More than 10,000 watching: turn it into a normal live stream with seconds of delay.

## Deep dive 3: recording and safety

- The recorder joins as a silent participant and saves separate tracks. Mixing happens later.
- Waiting room, password, lock, remove.
- With real end-to-end encryption the server can still forward, but can't record or write subtitles.

## What if it breaks?

| Failure | What happens |
|---|---|
| Media server | Clients get a new one by signal, 2–5 s gap |
| Signal server | Media goes on. Reconnect |
| UDP blocked | Relay over TCP 443 |
| Region | New meetings elsewhere, running ones move |

## Depth by level

- **Mid:** signals and media apart, SFU, UDP.
- **Senior:** simulcast, server choice, large meetings, reconnecting.
- **Staff:** traffic cost, regions, measuring quality, encryption against features.

## Test yourself

> [!question]- Why doesn't the server change picture sizes itself?
> Decoding and encoding live costs a lot and adds delay. The sender's device can do it for free.

> [!question]- Why not HTTP streaming like Netflix?
> It works with stored pieces of seconds. A conversation needs less than 0.2 seconds.

> [!question]- One person has bad internet. Do the others suffer?
> Not with an SFU. Only the stream to that person is reduced.

> [!question]- What do you measure to know a call was good?
> Loss, delay, jitter, frozen time, and how often people reconnect.

> [!question]- Why send sound first?
> It needs 30 times less data and carries the conversation.
