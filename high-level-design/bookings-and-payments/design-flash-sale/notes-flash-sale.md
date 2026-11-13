---
title: Flash Sale
tags: [hld, case-study, high-traffic, inventory, queue, redis]
difficulty: hard
last_revised:
---

# Flash Sale

![[diagram-flash-sale.excalidraw]]

> [!summary] 30-second answer
> Nearly every request will fail, so make failing cheap. A CDN serves the page, a waiting room mixes early arrivals and lets them in slowly, and a gate checks token and "one per person". One small Redis script checks and lowers the stock in a single step. Winners go into a queue and are saved at a calm pace. Unpaid items return after 10 minutes.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Exact start, reserve, pay in 10 min, return unpaid | Normal shop, delivery | No overselling, 500K/s, fair, normal shop unharmed |

## Numbers

| What | Working | Result |
|---|---|---|
| Requests | 5M people ÷ 10 s | 500K/s |
| Chance | 10K items ÷ 5M | 1 in 500, so 99.8% hear "no" |
| Redis | ~100K operations/s per node | Stock can be gone within about a second |

## API and data

- `GET /sales/{id}`: from the CDN, includes server time.
- `POST /sales/{id}/orders`: needs an entry token. `202` won, `409` already bought, `410` sold out.
- Redis: `stock:{sale}`, `buyers:{sale}`.
- PostgreSQL: orders, reservations. **This is the truth**, Redis is the fast gate.

## The path of a winner

page → waiting room → token → gate → Redis script → queue → order saved → pay → confirmed.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Redis script | Row lock in SQL | A single hot row can't take this |
| Waiting room | Everyone at once | We choose the speed, not the crowd |
| Lottery for early arrivals | First come, first served | Otherwise bots win by milliseconds |
| Separate servers | Shared | The shop must survive the sale |

## Deep dive 1: the decision in one step

```lua
if redis.call('SISMEMBER', KEYS[2], ARGV[1]) == 1 then return 'ALREADY' end
if tonumber(redis.call('GET', KEYS[1])) <= 0 then return 'SOLD_OUT' end
redis.call('DECR', KEYS[1])
redis.call('SADD', KEYS[2], ARGV[1])
return 'WON'
```

Redis runs a script without interruption, so no two buyers see the same "last one".

- **Too many buyers for one node?** Split the stock over 10 keys. When one is empty, try another. The end gets a little uneven, which is fine.
- Both keys must live on the same node: `{sale7}:stock`, `{sale7}:buyers`.

## Deep dive 2: Redis and the database

- Won in Redis, then lost before saving? The gate writes to the queue right after, and a job compares both lists.
- Redis dies: copies may miss the last moments. Pause, then `stock = total − orders in the database − orders in the queue`.
- If in doubt, sell a few too few. **Too few is a small loss, too many is a broken promise.**

## Deep dive 3: fairness and bots

- Login and a puzzle **before** the start, spread over hours, not at second zero.
- Tokens are signed, personal and valid once.
- Limits per account, card and address.
- "Sold out" with a waiting list: returned items go there first.

## What if it breaks?

| Failure | What happens |
|---|---|
| Redis | Pause, recalculate, go on |
| Queue slow | Winners see "we're saving your order" |
| Payment slow | Longer deadline for all |
| Waiting room | Closed means closed: show a static page, don't let everyone through |

## Depth by level

- **Mid:** cache, queue, one-step stock.
- **Senior:** funnel with numbers, expiry, comparing Redis and DB.
- **Staff:** fairness, isolation, rehearsal with real load, plan for stopping.

## Test yourself

> [!question]- Why not just add more servers?
> They all want the same stock number. More servers send more requests to the same place.

> [!question]- Where should most requests end?
> At the CDN. Every layer further in costs more.

> [!question]- Someone's 10 minutes end while they are paying. Then?
> Confirm only if the reservation is still valid. Otherwise try to take one item again, or refund.

> [!question]- What does the queue protect?
> The database, and the winners. They have their answer already, so saving may take seconds.

> [!question]- The countdown differs between phones. Problem?
> Yes. Use the server's time in the page, and refuse early orders on the server.
