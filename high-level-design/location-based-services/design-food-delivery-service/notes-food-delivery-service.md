---
title: Food Delivery Service
tags: [hld, case-study, geospatial, state-machine, real-time, matching]
difficulty: medium
last_revised:
---

# Food Delivery Service

![[diagram-food-delivery-service.excalidraw]]

> [!summary] 30-second answer
> An order is a row in PostgreSQL that only moves forward through fixed steps. Each step sends an event, and the kitchen, the courier search and alerts react to it on their own. Courier positions are a separate, much bigger stream: only the latest is kept in Redis, and only positions for active orders go on to the customer's map.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Find restaurants, order, pay, cook, assign, track | Restaurant sign-up, reviews, courier pay | No lost or doubled orders, <200 ms, survives mealtimes |

## Numbers

| What | Working | Result |
|---|---|---|
| Orders | 10M a day | ~120/s, ~600/s at mealtimes (5×) |
| Positions | 250K couriers ÷ 5 s | 50K/s |
| Ratio | 50,000 ÷ 600 | ~80 positions per order |

**Two workloads:** few, precious orders, and many positions that are worthless ten seconds later. Never put them in the same database.

## API and data

| Call | Notes |
|---|---|
| `GET /restaurants?lat&lng` | Open now, delivers here, estimated time |
| `POST /orders` | `Idempotency-Key`. `402` if payment is refused |
| `PATCH /orders/{id}` | Next status. `409` if that step isn't allowed |
| WebSocket `/orders/{id}/live` | Status and map |

- PostgreSQL: orders, items (name and price copied in), couriers
- Elasticsearch or PostGIS: restaurants
- Redis geo: latest position, expires after 30 s of silence
- Cheap storage: position history, for disputes

## The paths

**Order:** price check on the server → approve card → save → event → restaurant accepts → charge → find courier.

**Track:** courier → Redis → stream for active orders → live gateway → customer.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| SQL for orders | NoSQL | Money and strict status changes |
| Redis for positions | SQL | High write rate, no value once old |
| Events | A chain of calls | One slow part doesn't stop the rest |
| Charge after acceptance | Charge at once | Fewer refunds when a kitchen says no |

## Deep dive 1: order steps

```sql
UPDATE orders SET status = 'picked_up' WHERE id = :id AND status = 'ready';
```

Zero rows changed means someone was faster or the step isn't allowed.

- **Event and database must agree.** Write the event into an `outbox` table in the same transaction, and let a small job send it. Otherwise a crash between the two loses the event.
- Receivers may get an event twice, so handling it twice must be harmless.
- Every waiting step has a time limit: restaurant 5 minutes, courier offer 30 seconds.

## Deep dive 2: choosing a courier

- **Goal:** the courier arrives as the food is ready. Compare travel time with remaining cooking time.
- Score: lateness, direction of travel, current load, fairness.
- Reserve the courier while offering, so no one else can.
- **Greedy or in groups?** Taking the best courier for each order alone can be bad overall. Collecting orders for ~30 seconds and solving them together saves travel, at the price of a small wait.
- Combining two orders is fine if neither becomes late.

## Deep dive 3: arrival time

- Cooking + courier to restaurant + handover + drive to customer + finding the door.
- Learn each from history, by restaurant, hour and weather.
- Show a range early, and get more exact as steps finish.
- Being later than promised hurts more than a slightly longer promise.

## What if it breaks?

| Failure | What happens |
|---|---|
| No courier | Wider search, higher pay, then an honest message |
| Kitchen silent | Cancel after 5 minutes, release the card |
| Position lost | Last known place with its age |
| Redis geo lost | Full again within one update round, ~5 s |
| Rush hour | Longer times, smaller areas. Tracking may slow down, ordering may not |

## Depth by level

- **Mid:** order steps, geo search, tracking.
- **Senior:** outbox, repeated events, scoring, separate stores.
- **Staff:** group matching, surge rules, city by city split, model for times.

## Test yourself

> [!question]- Why copy the item price into the order?
> The menu will change. The bill must show what the customer agreed to.

> [!question]- Saved the order, crashed before sending the event. Now what?
> With an outbox the event is already in the database, and is sent when the job runs again.

> [!question]- Why isn't the nearest courier the best?
> They might wait 15 minutes at the counter, while someone finishing a delivery nearby would arrive just in time.

> [!question]- Should every position reach a customer?
> Only those of couriers with an active order, and only to that customer. It saves traffic and protects privacy.

> [!question]- What do you switch off first under overload?
> Recommendations, then map smoothness, then distant restaurants. Ordering and paying go last.
