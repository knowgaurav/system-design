---
title: Airbnb
tags: [hld, case-study, booking, geospatial, search, transactions]
difficulty: medium
last_revised:
---

# Airbnb

![[diagram-airbnb.excalidraw]]

> [!summary] 30-second answer
> Search and booking need opposite things. Search runs on an index that combines map, dates and filters, is cached heavily, and may be a few seconds old. Booking runs on PostgreSQL with one row per home and night. A short hold takes all nights in one transaction, the guest pays, and the hold becomes a booking or expires. Events keep the index up to date.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Search, home page, book, pay, host listings | Messages, review ranking, fraud | No double booking, search <500 ms, 99.99% up |

## Numbers

| What | Working | Result |
|---|---|---|
| Searches | 250M a day, peak 3× | ~2,900/s, ~8,700/s at peak |
| Bookings | 1M a day | ~12/s |
| Nights | 10M homes × 365 × 50 B | 3.65B rows, ~180 GB |
| Photos | 100M × 500 KB | 50 TB |

**12 bookings a second is easy for one database.** The difficulty is being correct, not being fast.

## API and data

| Call | Notes |
|---|---|
| `GET /search` | Place, dates, guests, filters, cursor |
| `POST /bookings` | With an `Idempotency-Key`. `409` if the dates are gone |
| `PUT /homes/{id}/nights` | Host blocks dates or changes prices |

- PostgreSQL: `homes`, `bookings`, `nights` (`home_id + date` unique, status, `held_until`, price)
- Elasticsearch: a copy for searching. Never the truth
- Redis: popular searches. S3 + CDN: photos

## The two paths

**Search:** map area + dates + filters → index → rank → photos from CDN.

**Book:** hold nights → pay → confirm → event → index, mail, host alert.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Two systems | One database for both | Search wants speed and copies, booking wants one exact truth |
| One row per night | A row with start and end | A unique key blocks overlaps without clever code |
| Hold with expiry | Open transaction while paying | Payment takes minutes |
| Recheck at booking | Trust search results | They may be seconds old |

## Deep dive 1: no double booking

```sql
UPDATE nights SET status = 'held', held_by = :booking, held_until = now() + interval '10 min'
WHERE home_id = :home AND date >= :check_in AND date < :check_out
  AND (status = 'free' OR (status = 'held' AND held_until < now()));
```

If the number of changed rows is less than the number of nights, roll back and return `409`.

- **Check-out day is not a night.** Someone can arrive the day another leaves.
- Always touch nights in date order, so two bookings can't wait for each other forever.
- Expired holds count as free in the query, so correctness doesn't depend on a clean-up job.

## Deep dive 2: searching by dates

- Keep free dates per home in the index and filter by them, along with map area.
- The index changes on each booking. Updating by events gives a delay of seconds.
- For large areas, show clusters on the map and cap results. No one reads 5,000 homes.
- Ranking: price, rating, past bookings, photo quality. Do it on the best few hundred.

## Deep dive 3: payment

1. Hold → 2. Reserve money on the card → 3. Confirm nights → 4. Take the money.

- Each step can be repeated with the same key.
- If step 3 fails, release the reservation.
- A job looks for bookings stuck between steps and finishes or cancels them.

## What if it breaks?

| Failure | What happens |
|---|---|
| Payment has no answer | Ask for its status using our key. Never blindly charge again |
| Index behind or down | Old results, or cached ones. Booking stays correct |
| Double click | Same key, same booking |
| Database primary | A synchronous copy takes over. Bookings pause for seconds, search doesn't |

## Depth by level

- **Mid:** separate search and booking, no overlap, photos on CDN.
- **Senior:** holds, idempotent payment, index updates, isolation.
- **Staff:** split by region, ranking and money flow, cancellations, tax and time zones.

## Test yourself

> [!question]- Why not just check "is it free?" and then insert?
> Two requests can both see "free". The check and the change must be one statement, or be protected by a unique key.

> [!question]- Would you lock the home in Redis?
> It can reduce wasted attempts, but the database must still decide. A Redis lock can expire or be lost.

> [!question]- A guest pays at minute 11. What now?
> Try to hold the same nights again. If that fails, refund automatically and say so.

> [!question]- Why may search be wrong but not booking?
> A wrong search result costs a click. A double booking leaves someone without a room.

> [!question]- In what time zone are the nights?
> The home's. Store plain dates, not moments in time.
