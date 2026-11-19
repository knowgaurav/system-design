# Archetypes

Use this file in Phase 1, after classifying the chapter. Each archetype gives:

- the **mechanism** the prototype must make visible,
- a **worked design map** for one representative problem,
- typical **flows** and **experiments**,
- **pitfalls** that would hide the lesson.

These are calibration examples, not templates to copy. The chapter in hand always wins: if it describes a different component, protocol, or tradeoff, follow the chapter. When a chapter spans several archetypes, combine the relevant sections.

## Contents

1. Real-time communication
2. Social media and feeds
3. Media streaming and delivery
4. Location-based services
5. Search and ranking
6. Bookings and payments
7. Distributed infrastructure
8. Asynchronous processing
9. Concept chapters

---

## 1. Real-time communication

**Representative problem**: chat (1:1 and group).
**Mechanism**: persistent client connections; routing a message to whichever gateway holds the recipient's connection; pub/sub fanout for groups; offline storage and delivery on reconnect; per-conversation ordering.

| Component | Fidelity | Implementation |
|---|---|---|
| Chat gateway ×3 | real | FastAPI WebSocket servers; register `user_id → gateway` on connect |
| Session registry | real | Redis hash |
| Message routing | real | Redis Pub/Sub, one channel per gateway instance |
| Message store | substitute | SQLite, index on `(conversation_id, sequence_number)` |
| Offline inbox | substitute | SQLite table, drained on reconnect |
| Push notifications | simulated | a notifier process that only logs `DELIVER` |

**Flows**: send to an online user → send to an offline user, then reconnect and drain → group message fanout.
**Experiments**: kill a gateway and watch clients reconnect and the registry update; per-conversation sequence numbers vs timestamps under concurrent senders; targeted routing vs broadcast to every gateway (message count).
**Pitfalls**: in demos, sender and recipient must sit on different gateways, or the routing hop never happens.

---

## 2. Social media and feeds

**Representative problem**: news feed.
**Mechanism**: fanout-on-write vs fanout-on-read, the hybrid approach for high-follower accounts, and feed cache hydration.

| Component | Fidelity | Implementation |
|---|---|---|
| Post service | real | FastAPI; writes the post, emits an event |
| Social graph | substitute | SQLite `follows(follower_id, followee_id)` with both indexes |
| Fanout workers ×2 | real | consume a Redis Stream of new posts, push post IDs into follower feeds |
| Feed cache | real | Redis sorted set per user, score = timestamp, trimmed to N entries |
| Feed service | real | reads the cache; merges in high-follower accounts' posts at read time |
| Media / CDN | skipped | — |

**Flows**: create post → fanout to follower feeds → read feed (cache hit) → read a feed that includes a high-follower account (pull and merge).
**Experiments**: push vs pull vs hybrid with one account having 10k followers (write amplification vs read latency); cold vs warm feed cache.
**Pitfalls**: seed a skewed follower graph (a few accounts with many followers). With a uniform graph, the high-follower problem never shows up.

---

## 3. Media streaming and delivery

**Representative problem**: video upload and playback.
**Mechanism**: chunked, resumable upload; an async processing pipeline with a status state machine; segmented playback; edge caching.

| Component | Fidelity | Implementation |
|---|---|---|
| Upload service | real | FastAPI; accepts numbered chunks, resumable by chunk index |
| Object storage | substitute | local `storage/` folder behind a small blob service |
| Processing workers ×2 | simulated | split the file into segments and fake renditions, with delay proportional to size |
| Metadata DB | substitute | SQLite; video status state machine (`uploading → processing → ready`) |
| CDN edge ×2 | simulated | caching reverse-proxy processes (in-memory LRU) with injected origin latency |
| Player | real | Python client: fetches the manifest, then segments; picks a rendition by measured throughput |

**Flows**: upload chunks → processing → ready → playback through an edge (miss, then hit).
**Experiments**: interrupt and resume an upload; edge hit ratio vs popularity skew; adaptive bitrate under throttled bandwidth.
**Pitfalls**: use random bytes, not real video. Real transcoding is slow and hides the pipeline behind tooling.

---

## 4. Location-based services

**Representative problem**: ride matching.
**Mechanism**: high-rate location ingestion, a geospatial index, nearest-K search, and matching with a reservation so two riders can't get the same driver.

| Component | Fidelity | Implementation |
|---|---|---|
| Location ingest | real | FastAPI endpoint or WebSocket receiving driver updates |
| Geo index | real | Redis GEO (`GEOADD`, `GEOSEARCH`) |
| Driver simulator | real | client moving N drivers on a grid, one update per second each |
| Matching service | real | radius search, then a driver lock via `SET NX` with TTL |
| Trip DB | substitute | SQLite; trip state machine |

**Flows**: driver location updates → rider request → nearby search → match with lock → trip lifecycle.
**Experiments**: update rate vs index write load; radius expansion when drivers are sparse; two riders racing for one driver, with and without the lock.
**Pitfalls**: if the chapter's lesson is the index itself (geohash, quadtree), build that index in its own service instead of hiding it inside Redis GEO.

---

## 5. Search and ranking

**Representative problem**: typeahead / autocomplete.
**Mechanism**: the offline index-build path vs the online query path; a prefix structure with precomputed top-K; freshness lag between them.

| Component | Fidelity | Implementation |
|---|---|---|
| Query log ingest | real | API appends searches to a Redis Stream |
| Aggregator | real | worker counting queries per time window |
| Index builder | real | builds a trie with top-K per node; writes a versioned snapshot |
| Suggest service ×2 | real | loads the snapshot into memory; hot-swaps on a new version (`STATE` event) |
| Prefix cache | real | Redis, for hot prefixes |

**Flows**: searches logged → aggregated → index rebuilt → new version served; a suggest query.
**Experiments**: rebuild interval vs freshness lag; precomputed top-K per node vs computing at query time; prefix cache on vs off.
**Pitfalls**: don't reach for a search engine unless the chapter is about that engine. The index structure is usually the lesson.

---

## 6. Bookings and payments

**Representative problem**: ticket booking.
**Mechanism**: contention on scarce inventory, temporary holds with expiry, idempotency, and a payment state machine.

| Component | Fidelity | Implementation |
|---|---|---|
| Booking service | real | FastAPI |
| Inventory DB | real | Postgres; row locks or conditional updates |
| Seat holds | real | Redis `SET NX EX` per seat |
| Payment provider | simulated | separate process with configurable latency and failure rate; calls back via webhook |
| Idempotency keys | real | Postgres unique constraint |

**Flows**: hold seats → pay → confirm; hold expires → seats released; payment retried with the same idempotency key.
**Experiments**: 100 concurrent buyers for 10 seats with no locking vs pessimistic vs optimistic (oversell count, latency); duplicate payment submission with and without an idempotency key; payment timeout racing hold expiry.
**Pitfalls**: this is the archetype where a substitute database breaks the lesson. SQLite serializes all writes, so contention never appears. Use a database with real concurrent transactions.

---

## 7. Distributed infrastructure

**Representative problems**: rate limiter, key-value store, unique ID generator, distributed cache.
**Mechanism**: shared state across instances, partitioning, replication and quorum, coordination.

Rate limiter example:

| Component | Fidelity | Implementation |
|---|---|---|
| API gateway ×3 | real | FastAPI; checks the limiter before forwarding |
| Limiter state | real | Redis; one atomic Lua script per algorithm |
| Backend | real | trivial echo service |
| Traffic client | real | bursty load generator |

Key-value store example:

| Component | Fidelity | Implementation |
|---|---|---|
| Storage node ×5 | real | processes with an in-memory dict plus an append-only file |
| Router | real | consistent hash ring with virtual nodes |
| Replication | real | N=3, with R and W configurable per request |

**Experiments**: token bucket vs sliding window log vs sliding window counter under bursts; per-instance local counters vs shared state (over-admission); adding or removing a node (keys moved); killing a node with W=2.
**Pitfalls**: race conditions are often the lesson. Show the naive, non-atomic version first, then the fix.

---

## 8. Asynchronous processing

**Representative problems**: job scheduler, web crawler, notification pipeline.
**Mechanism**: queue decoupling, worker pools, at-least-once delivery with idempotency, retries with backoff, dead-letter queues, backpressure, and delayed jobs.

| Component | Fidelity | Implementation |
|---|---|---|
| Job API | real | FastAPI |
| Queue | real | Redis Streams with consumer groups (`XREADGROUP`, `XACK`, `XAUTOCLAIM`) |
| Workers ×3 | real | configurable failure rate and duration |
| Scheduler | real | polls due jobs from a Redis sorted set |
| Job DB | substitute | SQLite; job status state machine |
| Dead-letter queue | real | a separate stream |

**Flows**: submit → execute → complete; fail → retry with backoff → dead-letter; delayed job.
**Experiments**: kill a worker mid-job (reclaim, duplicate execution, and why idempotency matters); producers faster than consumers (queue growth, backpressure); retry backoff strategies.
**Pitfalls**: use Kafka or RabbitMQ only when the chapter's lesson depends on their specific semantics (partitions, offsets, exchanges).

---

## 9. Concept chapters

**Representative concept**: consistent hashing.
**Shape**: the smallest topology that exercises the mechanism, plus a driver client. The experiments are the centerpiece.

| Component | Fidelity | Implementation |
|---|---|---|
| Node ×N | real | processes with an in-memory store and `/keys` endpoint |
| Router | real | hash ring with configurable virtual nodes |
| Driver | real | writes 10k keys, then adds and removes nodes |

**Experiments**: modulo hashing vs ring (percent of keys moved); virtual node count vs load spread.

Other concept chapters follow the same shape:

- **Consistency / CAP**: three replica processes and a router that can simulate a network partition; toggle between consistent and available behavior and watch reads diverge or fail.
- **Caching strategies**: cache-aside vs write-through vs write-back in front of a deliberately slow store; measure staleness and latency.
- **Leader election**: candidate processes competing for a Redis lease with TTL; kill the leader and time the failover.
- **Technology deep dives** (Kafka, Redis, a database engine): here the technology itself is the lesson, so it runs as **real** infrastructure even when it's heavy, configured as a single local node.
