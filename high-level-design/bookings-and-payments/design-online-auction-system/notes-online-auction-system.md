---
title: Online Auction
tags: [hld, case-study, bidding, concurrency, ordering, real-time]
difficulty: medium
last_revised:
---

# Online Auction

![[diagram-online-auction-system.excalidraw]]

> [!summary] 30-second answer
> All bids for one auction go into one line and are judged by one worker, so there is no race. The worker holds the current price, applies automatic bids, saves the result and then announces it. The end of the auction is just another event in the same line. Viewers get new prices over open connections.

## Scope

| In | Out | Quality targets |
|---|---|---|
| List, bid, automatic bids, live price, winner | Payment, ratings, fake bids | Highest valid bid wins, <100 ms answer, nothing after the end |

## Numbers

| What | Working | Result |
|---|---|---|
| Bids | 50M a day | ~580/s |
| One hot ending | assumed | 10K/s on a single auction |
| Views | 50 per bid | ~29K/s, from cache |
| Storage | 50M × 100 B × 365 | ~1.8 TB/year |

The average is easy. **The difficulty is thousands of bids on one item in the last seconds.**

## API and data

| Call | Notes |
|---|---|
| `POST /auctions/{id}/bids` | Maximum + `bid_id`. `409` too low, `410` ended |
| `GET /auctions/{id}` | From cache |
| Live channel | Price, end time, ended |

- `auctions`: price, winner, secret maximum, end time, status, version
- `bids`: never changed, only added

## The two paths

**Bid:** quick check against the cached price → line → judge → save → announce → answer.

**End:** timer → "close" message in the same line → judge → winner saved → mail and payment.

## Decisions to defend

| Way | Good | Weak |
|---|---|---|
| Lock the row | Simple, right | Everyone waits, slow at hot endings |
| Version number, try again | No waiting when quiet | Many repeats when busy |
| **One line per auction** | No conflicts, clear order | Needs a stream and a way to answer |

For most auctions the version check would do. Choose the line because of hot endings and clear order.

```sql
UPDATE auctions SET price = :new, winner = :user, version = version + 1
WHERE id = :id AND version = :seen AND end_time > now();
```

## Deep dive 1: automatic bids

The rule: **price = second-highest maximum + one step, but never above the highest maximum.**

- Nina 80, Omar 50 → Nina leads at 55.
- Omar raises to 100 → Omar leads at 85.
- Equal maximums → the earlier leads at that amount.
- Nothing is simulated step by step. One calculation is enough.
- The maximum is secret. Don't send it to the browser, and don't write it into logs.

## Deep dive 2: the end

- Timers: a sorted list by end time, checked every second. Or delayed messages.
- A late timer does no harm, because the judge compares the arrival time of each bid with the end.
- **Extension:** a bid within the last 2 minutes moves the end. The old timer finds a new end time and does nothing.
- Which time counts? When our service received the bid, stamped there once.

## Deep dive 3: showing prices

- One channel per auction, gateways subscribe only if they have viewers.
- For very busy auctions send the newest price a few times a second. Older ones are worthless.
- Each message has a number. Lower than the last one? Ignore.

## What if it breaks?

| Failure | What happens |
|---|---|
| Judge | Another takes over the line, state from the database |
| Saved but not announced | Next price or a reload shows it |
| Bid repeated | `bid_id` known, same answer |
| Timer service | Second one takes over. The judge checks the time itself |

## Depth by level

- **Mid:** bids, conflict handling, live price.
- **Senior:** one line, automatic bids, end as an event, repeats.
- **Staff:** hot auctions, regions with one home per auction, audit, manipulation.

## Test yourself

> [!question]- Two bids of 60 arrive together. Who wins?
> The first in the line. The second gets "too low, price is now 60".

> [!question]- Why isn't the closing job a separate process on the database?
> It could close while a valid bid is being judged. In one line there is a clear before and after.

> [!question]- How does the bidder get an answer if judging is asynchronous?
> The service waits for the result by `bid_id` for up to a second, or it arrives over the live channel.

> [!question]- Could one judge handle all auctions?
> One per auction is needed for order, but each worker can handle thousands of quiet auctions.

> [!question]- Why keep all bids?
> For disputes, for spotting fake bids, and to rebuild the state.
