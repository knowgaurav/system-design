---
title: Payment System
tags: [hld, case-study, payments, idempotency, ledger, reconciliation]
difficulty: hard
last_revised:
---

# Payment System

![[diagram-payment-system.excalidraw]]

> [!summary] 30-second answer
> Save the payment before calling the bank. A unique key from the shop makes repeats harmless. If the bank doesn't answer, the status is "unknown", never "failed", and we ask until we know. Finished payments go into an add-only ledger where every payment adds up to zero. Once a day our list is compared with the bank's.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Charge, refund, status, result messages | Fraud models, exchange rates, payouts | No double charge, fully traceable, 99.99% up |

## Numbers

| What | Working | Result |
|---|---|---|
| Payments | 10M a day | ~115/s, ~1,150/s at peak (10×) |
| Records | 10M × 500 B × 365 | ~1.8 TB/year before copies |

This load fits one well-built PostgreSQL. **Choose correctness, not scale, and say so.**

## API and data

| Call | Notes |
|---|---|
| `POST /payments` | Amount as whole paise or cents, card token, `Idempotency-Key` |
| `POST /payments/{id}/refunds` | Total never above the payment |
| `GET /payments/{id}` | The shop can always ask |

- `payments`: unique `shop + key`, status, amount, currency
- `attempts`: each call to a bank, with our own ID
- `ledger`: payment, account, amount with sign. No updates, no deletes
- `outbox`: messages waiting to be sent

**Never use decimals with rounding errors for money.** Whole units of the smallest coin.

## Life of a payment

`created → processing → succeeded | refused | unknown`, and `unknown → succeeded | refused` once we have asked.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| SQL with strong guarantees | NoSQL | Status, ledger and message must change together |
| Save before calling | Call, then save | After a crash we still know what we started |
| Ledger | One balance number | Shows how it came about, and errors can be found |
| Tokens from a card vault | Keep card numbers | Only a tiny part of the system must meet the card rules |

## Deep dive 1: idempotency

1. Insert `shop + key`. The unique rule lets one request win.
2. Loser finds the row: finished → same answer; running → "still in progress".
3. Same key but other amount → error, because the shop has a bug.
4. Keep keys for at least 24 hours, and longer than any shop repeats.

The same idea is used again towards the bank, with our own attempt ID.

## Deep dive 2: the ledger

Customer pays ₹1,000, our fee is ₹20:

| Account | Amount |
|---|---|
| Customer card | −1,000 |
| Shop | +980 |
| Our fees | +20 |
| **Sum** | **0** |

- A refund is a new set of lines with opposite signs.
- Balance = sum of lines. Save an in-between total each day for speed.
- Written in the same transaction as the status.

## Deep dive 3: telling the shop

- Event and status are saved together (outbox), then sent.
- Signed, with a time, so it can't be faked or replayed.
- Repeat after 1 minute, 5, 30, … up to 3 days. The shop must accept repeats.
- Order isn't guaranteed. The shop should ask for the status when in doubt.

## Daily check

Compare our list with the bank's file: in both and equal, only ours, only theirs, different amounts. Each difference becomes a case. This finds bugs that no test finds.

## What if it breaks?

| Failure | What happens |
|---|---|
| Bank silent | `unknown`, then ask |
| Bank down | Circuit breaker, other provider for **new** payments only |
| Crash after charging | Job checks old `processing` rows |
| Database primary | A synchronous copy takes over, so nothing confirmed is lost |

## Depth by level

- **Mid:** statuses, key, bank call, results to the shop.
- **Senior:** unknown state, ledger, outbox, daily check.
- **Staff:** several providers, regions, audits, legal rules per country.

## Test yourself

> [!question]- Can we retry with another provider after a timeout?
> No. The first may have charged. Only after it clearly says "refused" or "never seen".

> [!question]- Is "exactly once" possible here?
> Not on the network. We get the same effect with repeats plus a unique key.

> [!question]- Why isn't a row lock on the balance enough?
> It makes the number right, but doesn't explain it. And one busy account would become a queue.

> [!question]- The shop's key arrives twice at the same millisecond. What happens?
> Both try to insert, one gets a unique error and reads the other's result.

> [!question]- What do you measure?
> Success rate per bank and country, number of `unknown`, their age, and the daily differences.
