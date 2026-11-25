---
title: Load Balancer
tags: [hld, case-study, extras, networking, availability, health-check, routing]
difficulty: medium
last_revised:
---

# Load Balancer

![[diagram-load-balancer.excalidraw]]

> [!summary] 30-second answer
> Two layers. In front, fast packet spreaders (layer 4) send connections to proxies by a hash. The proxies (layer 7) end HTTPS, read the request, choose a server group by rules and a healthy server by "fewest open". Health checks every 5 seconds take sick servers out. All proxies are active and keep no user data, so losing one costs little.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Spread, health, live changes, HTTPS | Login, limits, caching | <1 ms added, 1M requests/s, 99.999% |

## Numbers

| What | Working | Result |
|---|---|---|
| Traffic | 1M/s × 20 KB × 8 | 160 Gbps |
| Machines | 1M ÷ 20K | 50, plus ~30% for failures |
| Failure noticed | 3 misses × 5 s | 15 s, less with real errors |

## Layer 4 or layer 7?

| | Layer 4 | Layer 7 |
|---|---|---|
| Sees | IP and port | Address, headers, cookies |
| Can | Pass on, very fast | Rules, HTTPS, repeats |
| For | Any protocol | HTTP |

Large systems use both: 4 in front, 7 behind.

## Choosing a server

| Method | Good for | Weak point |
|---|---|---|
| In turn | Equal servers, short requests | One slow request piles up |
| With weights | Different sizes | Weights must be kept up to date |
| **Fewest open** | Requests of different length | A server that fails quickly looks free |
| Hash | Cache per server | Uneven, popular keys |
| Best of two random | Many balancers | Not perfect |

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| All active | One waiting | Uses all machines, tested all the time |
| No sticky sessions | Sticky | Sessions in Redis, so servers can come and go |
| `/healthz` with a real check | Open port | Finds stuck programs |

## Deep dive 1: health

- **Active:** we ask every 5 s. **Passive:** we watch the real answers.
- Out after 3 misses, in again after 2 good ones, then slowly more requests.
- Don't check the database in `/healthz`. If it is slow, all servers would disappear at once.
- If more than half look sick, ignore the checks and send to all.

## Deep dive 2: who balances the balancer?

- DNS gives several addresses, but clients keep old answers for minutes.
- **Anycast:** many machines announce the same address. If one dies, the network leads to another.
- Small setup: two machines, a shared address, the second one takes over in seconds (VRRP).
- Open connections: consistent hashing in layer 4 keeps most of them on the same proxy.

## Deep dive 3: changes without breaks

- **Draining:** no new requests, open ones get up to 30 s, then stop.
- New settings to one proxy first, then the rest.
- WebSocket connections live for hours. Close them in portions.

## What if it breaks?

| Failure | What happens |
|---|---|
| Proxy | Its connections break, clients reconnect |
| Settings service | Proxies go on with the last settings |
| A data centre | Anycast or DNS leads elsewhere |
| Bad settings | Automatic return to the last good version |

## Depth by level

- **Mid:** methods, health checks, two machines.
- **Senior:** layer 4 and 7, draining, repeats.
- **Staff:** anycast, connection tables, overload, changes for thousands of services.

## Test yourself

> [!question]- Why can "fewest open" send everything to a broken server?
> It answers errors in 1 ms, so it always looks free. Count errors and take it out.

> [!question]- Difference to an API gateway?
> A gateway also does login, limits and changes to requests. It usually stands behind a load balancer.

> [!question]- Which requests may be repeated?
> `GET`, or those with an idempotency key. And only a few percent of all, or a small problem grows.

> [!question]- How does the server learn the real client address?
> Layer 7 adds `X-Forwarded-For`, layer 4 uses the PROXY protocol.

> [!question]- Do you always need one between your own services?
> No. The client itself can know the list and choose (or a small helper beside it does).
