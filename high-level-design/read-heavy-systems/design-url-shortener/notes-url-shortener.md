---
title: URL Shortener
tags: [hld, case-study, read-heavy, caching, id-generation]
difficulty: easy
last_revised:
---

# URL Shortener

![[diagram-url-shortener.excalidraw]]

> [!summary] 30-second answer
> It is a huge key-value lookup with about 100 reads per write. Creating a link takes a number from a shared counter, scrambles it, and Base62-encodes it into a 7-character code stored in DynamoDB. Opening a link checks CDN → local cache → Redis → DynamoDB and returns a `302`. Two separate stateless services, so redirects scale and survive on their own.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Shorten, custom alias, expiry, redirect | Analytics, accounts | 99.99% up (~52 min/year), <100 ms, unique, hard to guess |

## Numbers

| What | Working | Result |
|---|---|---|
| Writes | 10M/day ÷ 86,400 | ~120/s, peak (5×) ~600/s |
| Reads | 100 × writes = 1B/day | ~12K/s, peak ~60K/s |
| Rows in 10 years | 10M × 365 × 10 | 36.5B |
| Storage | 36.5B × 100 B | ~3.65 TB raw |
| DB reads at 95% cache hit | 5% of 60K/s | ~3K/s |
| Code space | 62⁶ / 62⁷ / 62⁸ | 57B / 3.5T / 218T |

100 B per row is optimistic, since many URLs are longer. At 500 B it is ~18 TB. The design does not change.

## API and data

| Call | Success | Errors |
|---|---|---|
| `POST /shorten` with `longUrl`, `customAlias?`, `expiresAt?` | `201` + short URL | `409` alias taken |
| `GET /{code}` | `302` + `Location` | `404` unknown, `410` expired |

`url_mappings`: **`short_code` (partition key)**, `original_url`, `created_at`, `expires_at` (optional, TTL)

## The two paths

**Write:** LB → Shorten service → validate URL → next ID from local block → permute → Base62 → conditional put → return link.
A custom alias skips ID generation and goes straight to the conditional put, after checking allowed characters and reserved paths.

**Read:** CDN → LB → Redirect service → local cache → Redis → DynamoDB → check expiry → `302`. Fill the caches on the way back.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Counter + Base62 | Hash + truncate | Unique by design, so no retry loop |
| `302` + `no-store` | `301` | Browsers remember a 301, so you can't expire or change the link |
| DynamoDB | PostgreSQL | Only key lookups; partitions itself as rows grow. Postgres is fine at small scale |
| Two services | One | Traffic differs 100×; creation can fail without hurting redirects |
| Redis cache-aside | DAX | Not tied to one database. DAX means less caching code |

## Deep dive 1: short codes

| | Counter + Base62 ✅ | Hash(URL + nonce), keep 8 chars |
|---|---|---|
| Uniqueness | Guaranteed by the ID | Must be checked on write |
| Coordination | Shared counter | None |
| Main weakness | Sequential, so guessable | Collisions: ~1 in 6,000 writes at 36.5B rows |
| Fix | Keyed permutation (Feistel) before encoding | Conditional put, new nonce, 3–5 tries |

- **Blocks:** each server reserves 1,000 IDs with one `INCRBY`. Fewer Redis calls, and creation keeps going through a short outage. A crash wastes some IDs, which is fine.
- **Why a nonce in the hash option:** without it, the same URL always gives the same code, so two users can't have different expiry dates.
- **Counter must never go backwards.** Redis replication is async, so a promoted replica can be behind. Resume above the highest block ever handed out. The conditional put is the last safety net.
- **Keep the counter and the cache on separate Redis instances.** With LRU eviction on a shared one, the counter key itself could be evicted.
- **Alternative:** an atomic counter item in DynamoDB. With blocks of 1,000 it gets under 1 call per second, and there is one less thing to run.
- **Hard to guess is not private.** With 7 characters and 36.5B links, at least 1 in 100 random codes is live. Rate-limit clients that hit many 404s, or use longer codes.

## Deep dive 2: fast redirects

| Layer | Problem it solves | Watch out for |
|---|---|---|
| CDN | Distance to the user | Needs `CDN-Cache-Control: max-age=60`, since browsers get `no-store` |
| Local cache | One viral link overloading one Redis shard | Every server has its own copy, so keep TTL very short |
| Redis Cluster | Most repeat reads | Limited memory: TTL + LRU |
| DynamoDB | Source of truth | Its TTL deletes late, so check `expires_at` yourself |

**One rule for every layer:** `ttl = min(default_ttl, expires_at - now)`, and purge when a link is edited or deleted.

## What if it breaks?

| Failure | What happens |
|---|---|
| A server or a zone | LB sends traffic to healthy zones; services hold no state |
| Cache Redis | Fall back to DynamoDB: slower, still up. The DB must be able to absorb the jump from ~3K/s to ~60K/s |
| Counter Redis | Creation continues until blocks run out; redirects are unaffected |
| Two servers get the same ID | Conditional put rejects the second; it takes another ID |

## Depth by level

- **Mid:** complete working flow, one code-generation method, a cache.
- **Senior:** compare both methods, counter failure, hot keys, invalidation, sizing.
- **Staff:** multi-region IDs, region loss, abuse and malicious links, cost, and what *not* to build yet.

**Multi-region IDs in one line:** give each region its own ID range, so regions never need to talk to each other.

## Test yourself

> [!question]- Why not just take the first 7 characters of a SHA-256?
> Truncating brings collisions back, so you need a uniqueness check and retries. It is also deterministic: same URL, same code.

> [!question]- Two users ask for the same alias at the same moment. What happens?
> Both try a "put only if absent". The database accepts one; the other gets `409`. Checking first and writing later would be a race.

> [!question]- A celebrity posts a link and one Redis shard is melting. What do you do?
> Adding shards won't help, because one key lives on one shard. Serve it from local memory on each server, and from the CDN.

> [!question]- A link expired a minute ago but still redirects. Where do you look?
> A cache whose TTL outlived the link (CDN, local or Redis), or a read path that trusted DynamoDB TTL instead of checking `expires_at`.

> [!question]- When would you choose 301?
> When links never change or expire, you don't need click counts, and cutting server traffic matters most.
