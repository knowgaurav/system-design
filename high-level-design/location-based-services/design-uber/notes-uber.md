---
title: Uber
tags: [hld, case-study, geospatial, matching, real-time, locking]
difficulty: hard
last_revised:
---

# Uber

![[diagram-uber.excalidraw]]

> [!summary] 30-second answer
> Drivers send their position every few seconds into Redis, grouped by hexagon cell. A request looks in the rider's cell and the rings around it, ranks drivers by arrival time, locks one, and offers the ride for 15 seconds. If there is no answer, it moves on. The lock avoids double offers, and a conditional update in PostgreSQL makes the final assignment certain. Everything is split by city.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Quote, request, match, live tracking, pay, rate | Shared and scheduled rides, driver sign-up | Match in ~10 s, one ride per driver, high availability |

## Numbers

| What | Working | Result |
|---|---|---|
| Rides | 10M a day | ~120/s, ~600/s at peak (5×) |
| Positions | 500K drivers ÷ 4 s | 125K/s |
| Ride rows | 10M × 80 B × 365 | ~300 GB/year |

500K drivers online at peak is an assumption. State yours: the rest follows from it.

## API and data

| Call | Notes |
|---|---|
| `POST /quotes` | Price and arrival time, fixed for a few minutes |
| `POST /rides` | Uses a quote. `202`: searching |
| Driver WebSocket | Position up, offers down |

- PostgreSQL: riders, drivers, rides, payments
- Redis: `cell → free drivers`, `driver → position, status`
- Cheap storage: route history, for the final price and disputes

## Life of a ride

`searching → assigned → arriving → in progress → finished → paid`, or cancelled along the way.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Positions in Redis | SQL or on disk | Only the newest counts, and it returns by itself in seconds |
| H3 hexagons | Geohash squares | Equal distance to neighbours, no long corners |
| Lock with expiry | Trust in luck | Stops two riders getting one driver |
| Split by city | Split by ID | Rides are local, and a failure stays local |
| Fixed quote | Price at the end | Riders want to know before they agree |

## Deep dive 1: finding drivers

| Method | Good | Weak |
|---|---|---|
| Scan with distance | Simple | Hopeless at scale |
| PostGIS | Exact, easy to query | Constant position updates are expensive |
| Geohash | Easy, works in any key-value store | Edge problem, uneven squares |
| Quadtree | Adapts to density | Rebalancing while everything moves |
| **H3** | Even rings, fixed cells | Needs a library, cells are approximate |

On a move, change the cell only when the driver crosses a border. Most updates only touch the position.

## Deep dive 2: exactly one driver

1. `SET driver:88 ride:501 NX EX 20` succeeds only if no one holds the lock.
2. Send the offer. Time to answer (15 s) is shorter than the lock (20 s).
3. On accept: update the ride **where status = 'searching'** and the driver **where status = 'free'**, in one transaction.
4. On decline or silence: remove the lock, but only if it is still ours.

The lock is there for efficiency. **The transaction is what guarantees it.**

## Deep dive 3: arrival time, price, surge

- **Arrival time:** road graph with shortcuts, live speeds, corrected by a model that knows past errors.
- **Price:** start + distance + time, times demand. Quote it, sign it, honour it.
- **Surge:** compare requests and free drivers per cell every minute. Smooth it over neighbours and time, so it doesn't jump at a border.

## What if it breaks?

| Failure | What happens |
|---|---|
| Redis cell data | Refills within one update round |
| Matching worker | Ride is still `searching`, another takes it over |
| Driver's connection | Before pickup: search again. During: record on the phone, send later |
| City region | Move that city to another region. Others don't notice |
| Payment | Finish the ride, charge again later |

## Depth by level

- **Mid:** positions, nearby search, ride states.
- **Senior:** lock plus transaction, cells, timeouts, split by city.
- **Staff:** group matching, surge stability, moving a city, abuse and false GPS.

## Test yourself

> [!question]- The lock ends while the driver taps "accept". Can two rides win?
> No. The conditional update allows only one change from `free` to `busy`.

> [!question]- Why rank by minutes?
> 500 metres across a river can mean 15 minutes of driving.

> [!question]- Why not send the request to ten drivers at once?
> Nine get an offer that disappears. They learn to ignore offers. It also creates a race.

> [!question]- Why does losing all positions matter so little?
> Every driver sends a new one within 4 seconds. Losing rides would be a disaster, so those are in PostgreSQL.

> [!question]- What does matching in groups gain?
> The best driver for A may be the only one near B. Solving both together lowers the total waiting time.
