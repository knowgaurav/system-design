---
title: Stock Exchange
tags: [hld, case-study, low-latency, matching-engine, sequencer, event-sourcing]
difficulty: hard
last_revised:
---

# Stock Exchange

![[diagram-stock-exchange.excalidraw]]

> [!summary] 30-second answer
> After login and risk checks, a sequencer gives every order a number and saves it. A matching engine per share works through that line on one thread, fully in memory: best price first, then earliest. Because the same input always gives the same result, a second engine stays identical by reading the same line, and can take over at once. Trades and prices are sent out as a numbered stream.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Limit and market orders, cancel, match, price stream | Settlement, broker apps, derivatives | <10 ms, 100K orders/s, fair, nothing lost |

## Numbers

| What | Working | Result |
|---|---|---|
| Time per order | 1 s ÷ 100K | 10 µs, if one thread did everything |
| Database call | ~1 ms | 100× too slow, so no calls while matching |

**The numbers forbid the usual design.** That is what the interviewer wants to hear.

## The order book

For each share, two sides:

| Buy (highest first) | Sell (lowest first) |
|---|---|
| 200 @ 50.00 | 60 @ 50.05 |
| 150 @ 49.95 | 70 @ 50.10 |
| | 90 @ 50.20 |

- Prices are in order. At each price there is a queue, first in, first out.
- A table `order number → place` lets a cancel happen in one step.
- Prices are whole numbers of the smallest step, never floating point.

## The path of an order

gateway → risk check → number + save → match → trades → price stream, and an answer to the broker.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| One thread per share | Many threads | No locks, always the same order |
| Save the inputs | Save the state after each order | Small, quick, and the state can be rebuilt |
| A counter decides order | Clocks | Even good clocks differ by more than 10 µs |
| Risk check before the line | Inside matching | Keeps the engine tiny |

## Deep dive 1: matching

Buy 100, limit 50.10:

1. Best sell is 60 @ 50.05 → trade 60 at 50.05.
2. Next 70 @ 50.10 → trade 40 at 50.10. 30 stay for sale.
3. Done. With 0 sellers left at ≤ 50.10, the rest would wait in the book.

- The price is always that of the order that was there first.
- A market order has no limit. Protect it with a maximum distance from the last price, or a thin book gives terrible prices.

## Deep dive 2: same result, twice

- The engine uses nothing from outside: no clock, no random, no other service. Times come with the order.
- So replaying the line gives exactly the same book and trades.
- **Take-over:** the second engine has processed the same numbers but stayed silent. When the first dies, it starts to speak. Trades carry numbers, so repeats are recognised.
- After a full restart: load a snapshot, replay what came after.

## Deep dive 3: speed and fairness

- The line is copied to other machines before matching (majority agrees). This is the largest part of the delay.
- Memory is prepared ahead, no garbage collection pauses, one CPU core reserved.
- Shares are spread over engines. A busy one gets its own.
- Prices go out by multicast, so everyone gets them at once. Equal cable length for equal chances.

## What if it breaks?

| Failure | What happens |
|---|---|
| Engine | The second continues in milliseconds |
| Sequencer | New leader, continues after the last agreed number |
| Broker's connection | On request, open orders are cancelled automatically |
| Extreme price move | Trading halts for some minutes |
| Lost price message | Gap in numbers → snapshot |

## Depth by level

- **Mid:** order book, price-time rule, stream of trades.
- **Senior:** one thread, sequencer, replay, take-over.
- **Staff:** agreement delay, opening auction, halts, audits, fairness of the network.

## Test yourself

> [!question]- Why does adding threads make matching slower?
> All orders of a share change the same book. Threads would wait for each other, and the order would become random.

> [!question]- Where is the point after which an order can't be lost?
> When the sequencer has saved it on a majority of machines.

> [!question]- Can you change an order's amount?
> Less: it keeps its place. More or another price: it goes to the back, or people would cheat.

> [!question]- Why must the engine never read the clock?
> The second engine would read another time and could decide differently.

> [!question]- Would Kafka work as the sequencer?
> The idea is the same: a numbered log. Its delay is milliseconds, fine for a crypto site, too slow for a top exchange.
