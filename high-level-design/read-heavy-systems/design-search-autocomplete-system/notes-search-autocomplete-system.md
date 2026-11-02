---
title: Search Autocomplete
tags: [hld, case-study, read-heavy, trie, batch-pipeline]
difficulty: easy
last_revised:
---

# Search Autocomplete

![[diagram-search-autocomplete-system.excalidraw]]

> [!summary] 30-second answer
> Never rank anything while the user is typing. An hourly job counts searches, scores them and builds a trie where every node already holds its top 5. Servers keep that trie in memory, so a request is a short walk and a read. Debouncing and a CDN remove most of the traffic before it reaches us.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Top 5 for a prefix, ranked by recent popularity, offensive queries removed | Personalisation, spelling, other languages, the results page | <100 ms, 99.99% up, new trends visible within 2 hours |

**The requirement that shapes everything:** two hours of staleness is allowed. That is what makes an offline build possible.

## Numbers

| What | Working | Result |
|---|---|---|
| Searches | 100M users × 10 a day | 1B/day, ~11,600/s |
| Lookups, one per keystroke | 1B × 20 characters | ~230K/s, peak (3×) ~700K/s |
| Lookups, debounced | 1B × 5 | ~58K/s, peak ~175K/s |
| Trie nodes | 100M queries, compressed, at most 2 per query | ~200M |
| Trie memory | 200M × ~100 B | ~20 GB, fits on one machine |
| Event logs | 1B × 100 B | ~100 GB/day |

## API and data

| Call | Returns |
|---|---|
| `GET /autocomplete?q=…&limit=5` | `200` with up to 5 strings, best first. No match is still `200` with `[]` |

- Clean the prefix first: lowercase, trim the start, collapse repeated spaces.
- Search event sent to Kafka: `query`, anonymous `user_id`, `timestamp`.
- Trie node: children + 5 query **IDs**. The text lives once in a lookup table.

## The two paths

**Read:** browser (debounce, local cache) → CDN → balancer → Autocomplete service → trie server → drop blocked items → return.

**Write:** search submitted → Kafka → raw events in S3 by hour → batch job counts, scores, filters, builds → versioned snapshot → trie servers load and swap.

The two paths only meet at the snapshot file, so a broken pipeline cannot take suggestions down.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Top 5 stored at each node | Database `LIKE 'x%'` + sort | An index finds matches fast, but still has to rank millions of them for one letter |
| Rebuild hourly | Update on every search | One 20-letter query touches ~20 lists. A read-only trie needs no locks |
| Trie in server memory | Prefix → top 5 in Redis | Shares prefixes and swaps one file. Redis is simpler to run but rewrites huge numbers of keys |
| Time decay | All-time counts | Old hits would never leave the list |
| Shard by prefix range | Shard by first letter | Letters are not equally busy |

## Deep dive 1: building and swapping the trie

- **Bottom-up build:** each node merges its children's top 5 with its own query and keeps the best 5. One pass over the tree.
- **Compression:** merge chains that have a single child. This cuts ~2B possible nodes to ~200M.
- **Swap:** load the new version beside the old one, then move one pointer. A request sees one version or the other, never half of each. The server needs memory for two copies.
- **Keep old versions** in storage, so rollback means pointing back.

## Deep dive 2: scoring and safety

- **Decay:** every hour, `score = score × 0.996 + searches this hour`. 0.996 is what halves a score in a week (0.5 to the power 1/168).
- **Why not a fixed 30-day window?** Scores fall off a cliff when a busy day leaves the window, and you must keep every day's counts.
- **Minimum distinct users:** drops rare queries, which may contain private data, and stops one bot from pushing a phrase. HyperLogLog counts users cheaply.
- **Two block lists:** one in the build, one checked on each request. The second removes a reported phrase in seconds.
- **Feedback loop:** people click what we suggest, which raises its score. Consider counting clicked suggestions for less.

## Deep dive 3: cutting traffic and sharding

- **Debounce 150 ms** saves more than any server change: 4× fewer calls.
- **CDN:** results are the same for everyone, so they cache well. Single letters are the hottest keys and are nearly always cached.
- **Freshness budget:** 1 hour build wait + a few minutes to load + 15 minutes in the CDN. Still under 2 hours.
- **Sharding:** the builder picks ranges by size and traffic and publishes a shard map. A prefix that spans shards, such as one letter, is precomputed and copied to all of them.
- **Trending in minutes:** a stream job over a 10-minute window writes a small list to Redis, merged on read. It needs the same safety filters. Only build it if asked.

## What if it breaks?

| Failure | What happens |
|---|---|
| Trie server | Other copies take over. Keep spare capacity, because loading 20 GB takes minutes |
| Kafka or batch job | The last trie keeps serving. Results age |
| Bad or empty build | Compare size and test known prefixes before publishing. Roll back if it gets through |
| Slow shard | Short timeout, show nothing. Normal search still works |
| Late reply | Browser drops any reply that doesn't match the current text |

## Depth by level

- **Mid:** trie with stored top 5, offline rebuild, debounce and cache.
- **Senior:** memory estimate, swap without locks, decay, uneven shards, pipeline failure.
- **Staff:** which requirement forces which design, privacy and abuse, feedback loop, what to leave out.

## Test yourself

> [!question]- The query is indexed. Why is the database still slow?
> The index orders by text, not popularity. For a short prefix it must read and rank millions of matches to find five.

> [!question]- What changes if suggestions must be fresh within 5 minutes?
> The hourly build is too slow. Keep it as the base and add a streaming layer for trending queries.

> [!question]- Two shards split the letter "s". Who answers a request for just "s"?
> Either one. The builder saw all queries before splitting, so it copied that answer to both.

> [!question]- Why store query IDs in the nodes?
> The same query appears in the lists of many nodes. An ID is 8 bytes; the text is about 20 and would be repeated each time.

> [!question]- How do you remove a harmful suggestion right now?
> Add it to the request-time block list, purge the affected prefixes from the CDN, and let the next build drop it for good.
