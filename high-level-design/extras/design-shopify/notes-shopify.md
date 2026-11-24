---
title: Shopify
tags: [hld, case-study, extras, multi-tenant, sharding, e-commerce, isolation]
difficulty: hard
last_revised:
---

# Shopify

![[diagram-shopify.excalidraw]]

> [!summary] 30-second answer
> Many shops share the same tables, always with `shop_id`. The platform is cut into about 100 complete parts, each with its own database, cache and workers, and a router knows which shop lives where. So a failure hits 1% of the shops, and a large shop can be moved to its own part. Pages come from the CDN. Stock is checked only at checkout, with a reservation and a safe way to repeat the payment.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Shop sites, products, stock, checkout, admin | Theme editor, apps, shipping | <200 ms pages, strict separation, Black Friday |

## Numbers

| What | Working | Result |
|---|---|---|
| Page views | 100K/s, 10× on Black Friday | 1M/s |
| Behind the CDN | 5% of 1M | 50K/s on ~100 parts = ~500/s each |
| Shops | 2M ÷ 100 parts | ~20,000 per part |

## How is it different from Amazon?

Amazon is one shop with a huge catalogue. Here there are two million small shops, and the question is: **how do they not disturb each other?**

## API and data

- Address in the browser → shop → part (from memory)
- `POST /checkouts` with `Idempotency-Key`
- Every table: `shop_id` first in the key
- Stock: `available`, `reserved` per variant

## The two paths

**Page:** CDN → router → part → cache → database copy.

**Buy:** reserve stock → payment → order → event for mail, apps, search.

## Decisions to defend

| Way | Cost per shop | Separation | For |
|---|---|---|---|
| Same tables + `shop_id` | Tiny | By rule | **Most shops** |
| Own part | High | Complete | Very large shops |
| Own database each | Medium, much care | Good | Not with 2M shops |

## Deep dive 1: parts

- A part is a full copy of the system for some shops. No calls between parts.
- **Moving a shop:** copy the data while running → follow the changes → stop writing for seconds → compare → change the router → delete later.
- A new version goes to one part first.
- Reports over all shops use a separate data store fed by events.

## Deep dive 2: checkout

```sql
UPDATE stock SET available = available - 1, reserved = reserved + 1
WHERE shop_id = 5120 AND variant_id = 88 AND available >= 1;
```

- Reservation ends after 10 minutes without payment.
- Payment repeated? Same key, same result.
- Several payment providers behind one common interface.

## Deep dive 3: noisy neighbours

- Limits per shop for requests, background jobs and database time.
- Fair queues: take work from each shop in turn, not in order of arrival.
- Known large sale: move the shop before, load the CDN, waiting line at checkout.

## What if it breaks?

| Failure | What happens |
|---|---|
| One part | 1% of shops, copy takes over |
| Router table old | Old part says "moved" |
| Cache | Limited load to the database, CDN carries most |
| Events late | Orders are fine, mails come later |

## Depth by level

- **Mid:** shops, products, orders, `shop_id`.
- **Senior:** parts, checkout, fair limits.
- **Staff:** moving shops, Black Friday plan, data per country, apps from outside.

## Test yourself

> [!question]- A developer forgets `shop_id` in a query. How is this caught?
> A common data layer adds or demands it, and tests run with two shops.

> [!question]- Why not split by order or product?
> One checkout would touch many databases. By shop, everything stays together.

> [!question]- One shop is larger than a part. What now?
> Its own part with more copies for reading, then split its orders by time or number.

> [!question]- How does a shop use its own domain?
> It points to us, we get a certificate automatically, and the router learns the name.

> [!question]- What do you switch off first on Black Friday?
> Reports, imports and suggestions. Never the checkout.
