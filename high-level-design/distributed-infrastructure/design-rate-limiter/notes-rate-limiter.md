---
title: Rate Limiter
tags: [hld, case-study, infrastructure, token-bucket, redis, concurrency]
difficulty: medium
last_revised:
---

# Rate Limiter

![[diagram-rate-limiter.excalidraw]]

> [!summary] 30-second answer
> Put it in the API gateway, so refused requests never reach a service. Each caller has a token bucket in Redis: two numbers, tokens and last time. A small script refills, checks and subtracts in one step, so several gateways can't use the same token. Split by caller over many Redis servers. If Redis fails, let requests through with a rough local limit.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Limits per user, key or address, per path and plan, clear refusal | Huge attacks, billing | <5 ms, 1M/s, right across servers |

## Numbers

| What | Working | Result |
|---|---|---|
| Memory | 100M callers × ~100 B | 10 GB |
| Redis servers | 1M/s ÷ 100K, at half load | 20, plus copies |

Memory is no problem. **The number of operations decides the size.**

## API and data

- `allow(caller, rule) → yes/no, remaining, wait`
- Refusal: `429`, `Retry-After`, remaining and limit in the headers
- Bucket: `rl:{rule}:{caller} → tokens, last`, expires when it would be full again
- Rules: in a database, pushed to gateways, kept in memory

## Where to put it?

| Place | Good | Weak |
|---|---|---|
| In the app | Saves calls | Can be removed by anyone |
| In each service | Knows details | Repeated work, refused late |
| **Gateway** | Early, one place | Knows little about the content |
| Own service | Usable by all | One more network step |

## Ways of counting

| Method | Memory | Exact? | Remark |
|---|---|---|---|
| Fixed window | 1 number | Up to 2× at the edge | Easiest |
| Log of times | 1 per request | Yes | Only for small limits |
| Sliding window | 2 numbers | Nearly | `now + last × remaining share` |
| **Token bucket** | 2 numbers | Yes, with bursts | Rate and burst set separately |
| Leaky bucket | A queue | Yes, smooth | Protects something that can't take bursts |

**Edge problem of the fixed window:** limit 100 a minute. 100 calls at 10:00:59 and 100 at 10:01:00 are 200 within two seconds.

## Deep dive 1: one step in Redis

```lua
local bucket = redis.call('HMGET', KEYS[1], 'tokens', 'last')
local now = redis.call('TIME'); now = now[1] + now[2] / 1000000
local rate, size = tonumber(ARGV[1]), tonumber(ARGV[2])
local tokens = tonumber(bucket[1]) or size
local last = tonumber(bucket[2]) or now
tokens = math.min(size, tokens + (now - last) * rate)
local allowed = tokens >= 1
if allowed then tokens = tokens - 1 end
redis.call('HSET', KEYS[1], 'tokens', tokens, 'last', now)
redis.call('EXPIRE', KEYS[1], math.ceil(size / rate) + 1)
return allowed and 1 or 0
```

- Without the script: two gateways read "1 token", both allow. One too many.
- The time comes from Redis, so different clocks don't matter.

## Deep dive 2: even faster

- **Remember refusals:** blocked for 3 seconds? The gateway answers itself until then.
- **Take tokens in groups:** a gateway takes 10 at once and spends them locally. Ten times fewer calls, slightly less exact.
- Several regions: a limit per region, or share counts every second and accept being a bit over. Exact worldwide counting would cost 100+ ms per request.

## Deep dive 3: open or closed?

- **Fail open:** limiter broken → allow. Right for most APIs.
- **Fail closed:** broken → refuse. For login attempts, sending SMS, or anything expensive.
- Decide per rule, and say it out loud in the interview.

## What if it breaks?

| Failure | What happens |
|---|---|
| Redis shard | Copy takes over. Some buckets start full again, harmless |
| Redis slow | Time limit of a few ms, then allow |
| Very busy caller | Block list in the gateway |
| Wrong rule | "Only log" mode first |

## Depth by level

- **Mid:** place, one method, 429.
- **Senior:** compare methods, the race, splitting, open or closed.
- **Staff:** regions, fairness between customers, limits by cost instead of count.

## Test yourself

> [!question]- Limit 100 a minute, 5 gateways. Why not 20 each?
> Traffic isn't spread evenly, and the number of gateways changes. Callers would be refused too early.

> [!question]- What do "rate" and "size" mean for the caller?
> Rate is the long-term speed. Size is how much they can do at once after a pause.

> [!question]- Is limiting by address enough?
> No. Many people share one, and attackers have many. Use it only for callers without login.

> [!question]- Why should clients add randomness when returning?
> Otherwise they all come back in the same second and are refused again.

> [!question]- One request loads 1 row, another exports a million. Same price?
> Better not. Let expensive ones take more tokens.
