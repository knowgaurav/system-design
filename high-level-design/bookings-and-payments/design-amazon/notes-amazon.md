---
title: Amazon
tags: [hld, case-study, e-commerce, inventory, saga, caching]
difficulty: medium
last_revised:
---

# Amazon

![[diagram-amazon.excalidraw]]

> [!summary] 30-second answer
> Browsing is a read problem: CDN for images, Redis for product pages, a search index for finding things. Buying is a correctness problem: an order service runs fixed steps (create, reserve stock, charge, ship), and every step has an undo. Stock lives in a SQL database, where one conditional update makes overselling impossible.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Search, product pages, cart, checkout, order status | Recommendations, returns, seller tools | <200 ms pages, no overselling, 10× on sale days |

## Numbers

| What | Working | Result |
|---|---|---|
| Page views | 100M users × 20 a day | ~23K/s, ~230K/s on sale days (10×) |
| Orders | 2M a day | ~23/s, ~230/s on sale days |
| Images | 100M products × 5 × 1 MB | 500 TB |

A thousand views per order: **spend caching on browsing, care on ordering.**

## API and data

| Call | Notes |
|---|---|
| `GET /search`, `GET /products/{id}` | Cached. Stock shown as "in stock" or "few left" |
| `PUT /cart/items` | Works without login |
| `POST /orders` | `Idempotency-Key`, answers `202` |

| Store | Holds | Why |
|---|---|---|
| Document store | Products | Every category has other fields |
| Elasticsearch | Search copy | Words + filters |
| Key-value store | Carts | Simple, must always accept a write |
| PostgreSQL | Stock, orders | Transactions |

## The two paths

**Browse:** CDN → product service → Redis → product store. Search → index.

**Buy:** cart → order created → stock reserved → card charged → event → packing, mail, invoice.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Steps with undo (saga) | One transaction everywhere | You can't hold a lock across a bank and a warehouse |
| Reserve at checkout | Reserve in cart | Most carts never become orders |
| Conditional update | Read, then write | Two buyers can't both take the last one |
| Copy price into the order | Point to the product | The price will change |

## Deep dive 1: never oversell

```sql
UPDATE stock SET available = available - 2, reserved = reserved + 2
WHERE product_id = :product AND warehouse_id = :warehouse AND available >= 2;
```

Zero rows changed means not enough left. No lock is held while the card is charged.

- A reservation has an end time. If payment doesn't finish, a job gives it back.
- One very hot product: split its stock into, say, 10 rows, and take from a random one.

## Deep dive 2: the order as steps

| Step | Undo |
|---|---|
| Create order | Mark as cancelled |
| Reserve stock | Release it |
| Charge card | Refund |
| Ship | Can't be undone, so it comes last |

- The order service saves its position after each step, so another copy can continue after a crash.
- Every step can be repeated without harm, thanks to the order number as key.
- **Central control or events only?** Central control is easier to follow and debug. Events alone are looser, but nobody sees the whole picture.

## Deep dive 3: carts and sale days

- A cart from the phone and one from the laptop are joined on login. Add up, never drop.
- Before a sale: fill caches, add servers early, switch off costly extras such as "people also bought".
- Limits per user and address keep bots from eating capacity.

## What if it breaks?

| Failure | What happens |
|---|---|
| Payment silent | Ask with the same key, then continue or undo |
| Order service crash | Open orders are found and continued |
| Search | Category pages from cache |
| Stock database primary | Buying pauses for seconds, browsing goes on |

## Depth by level

- **Mid:** split of browsing and buying, cache, stock check.
- **Senior:** saga, idempotency, hot products, carts.
- **Staff:** many warehouses, regions, cost of consistency, sale-day planning.

## Test yourself

> [!question]- Why not check the stock in Redis?
> As a fast first filter, yes. The final decision needs a store that doesn't lose writes.

> [!question]- The charge worked, then saving "paid" failed. What now?
> The order still says "reserved". The job repeats the charge with the same key, the bank answers "already done", and the order moves on.

> [!question]- Stock says 1, but the warehouse shelf is empty. Now what?
> It happens. Cancel, refund, apologise, and correct the count. Software can't remove the real world.

> [!question]- Why is shipping the last step?
> A parcel can't be rolled back. Do irreversible things after everything that can fail.

> [!question]- Which numbers may be old on a product page?
> Rating, stock hint, even the price for a minute. All are checked again when ordering.
