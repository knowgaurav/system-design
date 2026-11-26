---
title: CDN
tags: [hld, case-study, extras, caching, edge, anycast, invalidation]
difficulty: hard
last_revised:
---

# CDN

![[diagram-cdn.excalidraw]]

> [!summary] 30-second answer
> The network leads a user to the nearest of 300 places. There HTTPS ends, attacks are filtered, and the file comes from memory or SSD. If it is missing, one request goes to a middle layer, and from there one to the origin, while all others wait. Changes: best by a new file name, otherwise by lifetime or a worldwide purge in seconds.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Nearest place, copies, removal, HTTPS | Video encoding, programs at the edge | <30 ms, 95% hits, 100 Tbps, attacks |

## Numbers

| What | Working | Result |
|---|---|---|
| Missing at the edge | 5% of 10M/s | 500K/s |
| Reaching origins | 10% of these | ~50K/s, over all customers |
| Traffic per place | 100 Tbps ÷ 300 | ~330 Gbps on average |

## API and data

- Customer: address, origin, rules, certificate. `POST /purge`
- Key of a copy: host + path + chosen parameters + variant (language, picture format)
- Per place: memory for the most popular, SSD for the rest, consistent hashing over its machines

## The path of a request

routing → edge → HTTPS, filter → memory → SSD → shield → origin. The answer is passed on while it is loading and saved on the way.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Middle layer | Directly to the origin | One question per file instead of 300 |
| Anycast | DNS only | Quick change on failure, spreads attacks |
| New file names | Purging | No doubt about which version |

## Deep dive 1: to the nearest place

| | DNS | Anycast |
|---|---|---|
| How | Answer depends on where the question comes from | Same address everywhere, network chooses |
| Change | After the DNS lifetime | Within seconds |
| Weak point | Sees the DNS server, not the user | "Near" in the network isn't always fast |

Many use both, with measured times to correct bad choices.

## Deep dive 2: when a copy ends

- **Thousands at once:** only the first request asks the origin, the others wait (request coalescing).
- **`stale-while-revalidate`:** give the old one, renew behind.
- **`stale-if-error`:** give the old one if the origin fails.
- Mix lifetimes a little, so not all files end in the same second.

## Deep dive 3: purge

- One command goes to all places through a message system, each reports back.
- Tags: "everything with product-7" instead of single addresses.
- A place that was offline must catch up on missed purges before it answers again.

## Deep dive 4: safety

- Certificates per customer, renewed automatically. The user connects nearby, so the handshake is quick.
- Attack: spread over all places, drop senseless packets, limit per address, question for browsers.
- Never store answers with `Set-Cookie`, `private`, or with login, unless a rule says so.

## What if it breaks?

| Failure | What happens |
|---|---|
| A machine in a place | Its keys move to the neighbours |
| A place | Announcement is withdrawn, users go to the next |
| Shield | Edge asks another shield |
| Origin | Old copies |

## Depth by level

- **Mid:** edge, lifetime, origin.
- **Senior:** middle layer, thundering herd, purge, key.
- **Staff:** anycast, cost of traffic, attacks, contracts with networks.

## Test yourself

> [!question]- Hit rate falls from 95% to 90%. How bad is it?
> The origin gets twice as much, 10% instead of 5%.

> [!question]- Why not store a file on its first request?
> Many files are asked for only once. Saving at the second request spares the SSD.

> [!question]- Can a CDN help with pages for logged-in people?
> Yes: near HTTPS, kept-open connections to the origin, and the static parts of the page.

> [!question]- How is a 10 GB file handled?
> In pieces of some MB, each stored alone. A request for a part loads only this part.

> [!question]- What happens if `?utm=` is part of the key?
> Each campaign makes its own copy, and the hit rate falls.
