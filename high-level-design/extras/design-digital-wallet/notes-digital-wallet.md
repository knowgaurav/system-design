---
title: Digital Wallet
tags: [hld, case-study, extras, ledger, transactions, idempotency, consistency]
difficulty: hard
last_revised:
---

# Digital Wallet

![[diagram-digital-wallet.excalidraw]]

> [!summary] 30-second answer
> A ledger that only grows: every transfer is two lines whose sum is zero. Lines and both balances change in one database transaction, with rows locked in a fixed order. An idempotency key makes a repeat harmless. Moves to and from banks run as steps with a saved state, because a bank can be slow or unsure. Every night we compare our ledger with the banks.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Balance, send, top up, withdraw, history | Loans, currencies, cards | Correct to the cent, no double spending, <1 s |

## Numbers

| What | Working | Result |
|---|---|---|
| Transfers | 50M a day, 10× peak | ~580/s, peak ~5,800/s |
| Ledger | 100M lines a day × 200 bytes | ~7.3 TB a year |

## How is it different from a payment system?

A payment system moves money **between a card and a shop** through outside partners. A wallet mostly moves money **inside our own books**. So the inner move can be one strict transaction.

## API and data

- `POST /transfers` with `Idempotency-Key`
- `entries`: transfer, account, amount, time. Only adding, never changing
- `accounts`: balance, version. `transfers`: state, key
- Company accounts too: bank, fees. So also a top-up has two sides

## The paths

**Send:** key seen? → limits, fraud → lock both rows → enough? → two balances, two lines → commit → event.

**Top up:** `PENDING` → bank collects → confirmed → bank account −, wallet +.

**Withdraw:** take the money out of the wallet **first** into "on its way" → bank → done, or put back.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Ledger + saved balance | Balance only | Checkable, explainable, still fast |
| Strict transaction | Events later | Money may never be visible twice or missing |
| Correcting line | Changing a line | The past must stay as it was |

## Deep dive 1: no double spending

```sql
UPDATE accounts SET balance = balance - 2500
WHERE id = 'asha' AND balance >= 2500;
```

- Zero rows changed: not enough money.
- Lock in order of the account ID, or two opposite transfers block each other for ever.
- Idempotency key saved in the **same** transaction.

## Deep dive 2: accounts on different parts

- Split by account when one database is too small. Then two databases must agree.
- Steps with repair (saga): Asha −25 to "on its way" → Ben +25 from "on its way". If the second fails: repeat, or put it back.
- Every step has two lines, so the sum is zero at every moment.
- Two-phase commit is also possible, but blocks if the coordinator dies.

## Deep dive 3: busy accounts

- Large shop: 50 partial accounts. Receiving is spread, spending needs collecting first.
- Or gather small payments and post them each second as one line plus details.

## What if it breaks?

| Failure | What happens |
|---|---|
| App repeats | Same key, same answer |
| Bank silent | `PENDING`, ask for the state |
| Crash before commit | Nothing happened |
| Night check finds a difference | Freeze, alarm, correcting line by a person |

## Depth by level

- **Mid:** transaction, balance, key.
- **Senior:** double entry, bank steps, order of locks.
- **Staff:** accounts on different parts, nightly check, rules and audits.

## Test yourself

> [!question]- Why store cents as whole numbers?
> Decimal floats can't show 0.1 exactly. Small errors would add up.

> [!question]- May the balance be read from a copy?
> For showing it, yes. For spending, never.

> [!question]- Why save `PENDING` before calling the bank?
> After a crash we know that something may have happened and can ask.

> [!question]- Fraud check is down. What now?
> Allow small amounts to known people, hold the rest. That is a business decision.

> [!question]- How do you prove that the system is right?
> All lines add up to zero, every balance equals its lines, and the bank account matches the bank.
