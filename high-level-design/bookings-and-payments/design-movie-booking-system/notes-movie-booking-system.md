---
title: Movie Booking
tags: [hld, case-study, booking, concurrency, transactions, real-time]
difficulty: medium
last_revised:
---

# Movie Booking

![[diagram-movie-booking-system.excalidraw]]

> [!summary] 30-second answer
> Lists of films and shows come from cache. For booking, every seat of every show is one row. Holding seats is one conditional update that must change exactly as many rows as seats were chosen. The hold lasts 8 minutes, no lock stays open, and after payment "held" becomes "sold". Open seat maps get changes live, but the database always decides.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Films and shows by city, seat map, hold, pay, ticket | Snacks, reviews, cinema tools | No seat twice, <200 ms, 100× on release days |

## Numbers

| What | Working | Result |
|---|---|---|
| Bookings | 1M a day | ~12/s, ~120/s at peak |
| Views | 100 per booking | ~1,200/s, cached |
| Release day | 100× on a few shows | The crowd wants the same few hundred seats |

## API and data

| Call | Notes |
|---|---|
| `GET /shows?city&film&date` | Cached for minutes |
| `GET /shows/{id}/seats` | Then live changes |
| `POST /shows/{id}/holds` | All seats or none. `409` names the taken ones |
| `POST /holds/{id}/pay` | With `Idempotency-Key` |

- `show_seats`: `show_id + seat` (key), price, state, `hold_id`, `held_until`
- `bookings`: hold, amount, status, ticket code

Rows are created when the cinema publishes a show.

## The two paths

**Look:** city + day → cache → films and times.

**Book:** seat map → hold → pay → sold → ticket.

## Decisions to defend

| Way to hold | Good | Weak |
|---|---|---|
| Open transaction with locks | Simple | Locks for minutes while someone finds their card |
| Redis lock with end time | Very fast | Can be lost, then two people pay |
| **State + end time in SQL** | One truth, ends by itself | A few more writes, no problem at 120/s |

## Deep dive 1: holding seats

```sql
UPDATE show_seats SET state = 'held', hold_id = :hold, held_until = now() + interval '8 min'
WHERE show_id = :show AND seat IN ('F7','F8')
  AND (state = 'free' OR (state = 'held' AND held_until < now()));
```

Changed 2 rows: done. Changed 1: roll back and answer `409`.

- Two people choosing `F7,F8` and `F8,F7` could block each other. Lock seats in sorted order first.
- After payment: `… SET state = 'sold' WHERE hold_id = :hold AND held_until > now()`, and count the rows again.

## Deep dive 2: the live seat map

- Load once, then receive changes: held, free, sold.
- Someone else's hold is shown as taken, without a name.
- Many viewers: collect changes for half a second.
- If updates stop, load again every 10 seconds. The map is a help, not a promise.

## Deep dive 3: release day

- A waiting room in front of the show lets in about as many people as there are free seats, times two or three.
- Prepare caches and rows ahead. Shows are split by cinema, so one film doesn't slow others.
- Limit seats per person and holds per account, or bots hold everything without paying.

## Compared with similar problems

| | Movie | Airbnb | Flash sale |
|---|---|---|---|
| What is scarce | One exact seat | Several nights in a row | Any one of many |
| Protected by | Row per seat | Row per night | A counter |

## What if it breaks?

| Failure | What happens |
|---|---|
| Payment silent | Ask for the result, seats stay held a bit longer |
| Paid too late | Take the seats if free, otherwise refund |
| Live updates down | Reload, booking stays right |
| Database primary | Copy takes over, booking pauses for seconds |

## Depth by level

- **Mid:** tables, hold, pay.
- **Senior:** conditional update, expiry without a job, live map.
- **Staff:** release days, bots, groups and single seats, refunds in bulk.

## Test yourself

> [!question]- Why create all seat rows ahead?
> So a hold is an update of rows that exist, and the key prevents a second owner.

> [!question]- What if the clean-up job stops?
> Nothing wrong happens. Old holds count as free by their time. Only the map looks fuller than it is.

> [!question]- Could Redis still help?
> Yes, as a fast filter in front on release days. The database still decides.

> [!question]- Which isolation level do you need?
> The normal one is enough, since each update checks the state itself.

> [!question]- Why show a countdown?
> The person knows the deadline, and support gets fewer calls. The server's time counts, not the browser's.
