# Design Tinder — Design Map

**Source:** `design-tinder.pdf` (Sections 1–7, including deep dives on Location-Based Discovery, Match Detection at Scale, Real-Time Notifications, and Handling High Traffic).

## Archetypes and Core Mechanism

- **Archetypes:** Location-based services (§4.2, §6.1), Real-time communication (§4.3, §4.4, §6.3), and Distributed infrastructure (§6.2 atomic match detection).
- **Core mechanism:** Make Tinder's geospatial discovery pipeline (`Redis GEO` + mutual preference/swiped filtering + profile/recommendation caching), atomic mutual-like match detection (`Redis` Lua script vs non-atomic race), and stateful real-time delivery across replicated WebSocket Gateways (`online_users` hash + Redis Pub/Sub + offline push queue) visibly execute hop by hop.

## Components

| Component | Chapter section | Fidelity | Implementation | Port(s) |
|---|---|---|---|---|
| Profile Service | §3.1, §4.1, §6.4 | real | FastAPI process; stores profile & preferences in SQLite, indexes coordinates in Redis GEO, invalidates `profile:{user_id}` cache | 8000 |
| Recommendation Service | §3.2, §4.2, §6.1 | real | FastAPI process; checks recommendation cache, runs Redis GEO radius search, filters mutual preferences & `already_swiped`, ranks, hydrates via profile cache / DB | 8100 |
| Swipe Service | §3.3, §4.3, §6.2 | real | FastAPI process; persists swipes, runs atomic Redis Lua match detection on `liked_by` sets, writes canonical matches, calls Notification Service | 8200 |
| Messaging Service | §3.4, §4.4 | real | FastAPI process; validates active match, persists messages, routes to recipient's WebSocket Gateway via Redis `online_users` + Pub/Sub or calls Notification Service if offline | 8300 |
| Notification Service | §4.3, §6.3 | real | FastAPI process; checks Redis `online_users`, publishes real-time alerts to recipient's WebSocket Gateway channel or enqueues offline push notification | 8400 |
| WebSocket Gateway ×2 | §4.4, §6.3 | real | Two stateful FastAPI WebSocket processes (`INSTANCE_ID=1`, `INSTANCE_ID=2`); maintain Redis `online_users` hash, consume `ws:gateway:{instance_id}` Pub/Sub, forward outbound chat frames to Messaging Service | 8501, 8502 |
| Redis | §4.2–4.5, §6.1–6.4 | real | Single Redis container in Docker Compose; real `GEOADD`/`GEOSEARCH`, TTL caches, `already_swiped` & `liked_by` sets + atomic Lua script, `online_users` hash, gateway Pub/Sub, and `push_queue` list | 6379 |
| Location Service | §4.2, §6.1 | substitute | Redis GEO adapter (`redis_store.py`) called directly by Profile Service and Recommendation Service, matching §6.1's Hybrid Approach pipeline without a thin proxy process | Shared Redis 6379 |
| Profile & Match DB (PostgreSQL) | §5.1, §5.2 | substitute | SQLite (`aiosqlite`) tables `users`, `preferences`, `matches` with unique canonical match constraint `(user_id_1, user_id_2)` and user lookup indexes | Embedded (`tinder.db`) |
| Swipe & Message DB (Cassandra) | §5.1, §5.2 | substitute | SQLite (`aiosqlite`) tables `swipes` and `messages` with composite primary keys `(swiper_id, swiped_id)` and `(match_id, message_id)` matching Cassandra's partition + clustering keys | Embedded (`tinder.db`) |
| Push Notification Providers (APNs / FCM) | §4.3, §6.3 | simulated | Offline notifications enqueue into Redis `push_queue:{user_id}` and log `ENQUEUE` / simulated `DELIVER` | — |
| API Gateway | §3.5, §4.5 | skipped | Clients call services directly; JWT auth and routing are not the chapter's core lesson | — |
| Media Service, Object Storage (S3), CDN | §4.1, §4.5 | skipped | Profiles carry static CDN photo URL strings; binary upload, resizing (100px/400px/1200px), and edge delivery are out of scope | — |
| Demo & Experiment Clients | §3, §6 | real | Async `httpx` + `websockets` scripts in `clients/` and `experiments/` | Ephemeral |

**Fidelity notes:** Redis runs as real infrastructure in Docker Compose because five chapter lessons depend directly on its semantics (`GEOADD`/`GEOSEARCH`, atomic Lua execution vs race conditions, TTL caching, `online_users` hash, and per-gateway Pub/Sub routing). PostgreSQL and Cassandra are substituted by SQLite (`aiosqlite`) with matching composite primary keys and unique constraints because database cluster topology is not the chapter's lesson, keeping the local stack small and the application package within the 600-line readability budget.

## Vocabulary

| Chapter term | Code name |
|---|---|
| Profile Service | `profile_service` (`src/design_tinder/profile_service/app.py`) |
| Recommendation Service | `recommendation_service` (`src/design_tinder/recommendation_service/app.py`) |
| Swipe Service | `swipe_service` (`src/design_tinder/swipe_service/app.py`) |
| Messaging Service | `messaging_service` (`src/design_tinder/messaging_service/app.py`) |
| Notification Service | `notification_service` (`src/design_tinder/notification_service/app.py`) |
| WebSocket Gateway | `websocket_gateway` (`src/design_tinder/websocket_gateway/app.py`, `INSTANCE_ID=1`, `2`) |
| Users / Preferences / Matches tables | SQLite tables `users`, `preferences`, `matches` (`src/design_tinder/database.py`) |
| Swipes / Messages tables | SQLite tables `swipes`, `messages` (`src/design_tinder/database.py`) |
| Redis GEO index | `user_locations` (`GEOADD` / `GEOSEARCH` in `src/design_tinder/redis_store.py`) |
| Profile cache | `profile:{user_id}` (Redis string, JSON, TTL) |
| Recommendation cache | `recs:{user_id}:{lat_bucket}:{lon_bucket}` (Redis string, JSON, TTL) |
| Already-swiped set | `already_swiped:{user_id}` (Redis set) |
| Pending likes set | `liked_by:{user_id}` (Redis set; members are users who liked `user_id`) |
| Online connection registry | `online_users` (Redis hash: `user_id -> gateway_instance_id`) |
| Gateway Pub/Sub channel | `ws:gateway:{instance_id}` carrying `TraceEnvelope[RealtimeEvent]` |
| Push notification queue | `push_queue:{user_id}` (Redis list) |
| Swipe action (`like` / `pass`) | `SwipeAction` (`StrEnum`) |
| Match status (`active` / `unmatched`) | `MatchStatus` (`StrEnum`) |
| Message status (`delivered` / `sent`) | `MessageStatus` (`StrEnum`) |
| Match / chat real-time payload | `RealtimeEvent` (Pydantic model) |

## Flows

Flows are ordered producer-first, following Section 4's core user journey (`Create Profile -> Discover -> Swipe & Match -> Chat`). Each numbered step is one function in its service's `app.py`.

### Flow 1 — Profile Management (§3.1, §4.1, §6.4)

1. `client -> profile_service` (`PUT /users/{user_id}/profile`): `upsert_user_profile` — accept profile, preferences, and coordinates and run steps 2–4.
2. `profile_service -> database`: `save_profile_and_preferences` — upsert `users` and `preferences` rows (`WRITE`).
3. `profile_service -> redis`: `index_user_location` — update `user_locations` via `GEOADD` (`WRITE`).
4. `profile_service -> redis`: `invalidate_profile_cache` — delete `profile:{user_id}` so discovery reads fresh data (`STATE`).

### Flow 2 — Location-Based Discovery (§3.2, §4.2, §6.1)

1. `client -> recommendation_service` (`GET /recommendations`): `get_recommendations` — accept `(user_id, latitude, longitude, limit)` and run steps 2–6.
2. `recommendation_service -> redis`: `check_recommendation_cache` — read `recs:{user_id}:{lat_bucket}:{lon_bucket}` (`CACHE_HIT` returns immediately; `CACHE_MISS` continues).
3. `recommendation_service -> redis`: `find_nearby_users` — update requester coordinates and run `GEOSEARCH user_locations` within requester's `max_distance_km` (`READ`).
4. `recommendation_service -> redis + database`: `filter_and_rank_candidates` — exclude `already_swiped:{user_id}` (`READ`), enforce mutual age/gender preferences, and rank by profile completeness + recency (`STATE`).
5. `recommendation_service -> redis + database`: `fetch_candidate_profiles` — batch-read `profile:{id}` from Redis (`CACHE_HIT` / `CACHE_MISS`), query SQLite for misses (`READ`), and populate cache (`WRITE`).
6. `recommendation_service -> redis`: `cache_recommendations` — write ranked batch to `recs:{user_id}:{lat_bucket}:{lon_bucket}` with TTL (`WRITE`) and return `200 OK`.

### Flow 3 — Swiping, Atomic Match Detection, and Match Notifications (§3.3, §4.3, §6.2, §6.3)

1. `client -> swipe_service` (`POST /swipes`): `submit_swipe` — accept `(user_id, target_user_id, action)` and run steps 2–5.
2. `swipe_service -> database + redis`: `record_swipe_action` — persist `(swiper_id, swiped_id, action)` in `swipes` and `SADD already_swiped:{user_id}` (`WRITE`).
3. `swipe_service -> redis`: `detect_mutual_like` — on `like`, execute the atomic Lua script on `liked_by:{user_id}` / `liked_by:{target_user_id}` (if reverse like exists: `SREM` and return match; else `SADD` pending like) (`LOCK` / `WRITE`).
4. `swipe_service -> database`: `create_match_record` — on mutual like, insert canonical `(min(a, b), max(a, b))` into `matches` (`WRITE`).
5. `swipe_service -> notification_service` (`POST /notifications`): `notify_matched_users` — request real-time match notifications for both users (`CALL`).
6. `notification_service -> redis`: `deliver_user_notification` — look up `online_users` (`READ`); if online, `PUBLISH` `TraceEnvelope[RealtimeEvent]` to `ws:gateway:{instance_id}` (`PUBLISH`); if offline, `RPUSH` to `push_queue:{user_id}` (`ENQUEUE`).
7. `websocket_gateway -> client`: `consume_gateway_channel` — receive `ws:gateway:{instance_id}` message (`CONSUME`) and push over the active WebSocket (`DELIVER`).

### Flow 4 — 1-on-1 Messaging with Online Routing and Offline Fallback (§3.4, §4.4, §6.3)

1. `client -> websocket_gateway` (`WS /ws/{user_id}`): `handle_client_connection` — `HSET online_users` on connect (`STATE`), forward outbound chat frames via HTTP `POST /matches/{match_id}/messages` (`CALL`), and `HDEL online_users` on disconnect (`STATE`).
2. `messaging_service -> database`: `validate_active_match` — verify sender belongs to an `active` match in `matches` (`READ`; reject non-matches with `403` and `REJECT`).
3. `messaging_service -> database`: `persist_chat_message` — insert time-ordered row into `messages` partitioned by `match_id` (`WRITE`).
4. `messaging_service -> redis + notification_service`: `route_message_to_recipient` — check `online_users` (`READ`); if online, `PUBLISH` to `ws:gateway:{recipient_gateway}` (`PUBLISH`, status `"delivered"`); if offline, `CALL` `notification_service` to enqueue push (`ENQUEUE`, status `"sent"`).
5. `recipient_websocket_gateway -> recipient_client`: `consume_gateway_channel` — push message over recipient's WebSocket (`CONSUME` -> `DELIVER`).
6. `reconnecting_client -> messaging_service` (`GET /matches/{match_id}/messages`): `fetch_conversation_history` — read missed messages ordered by `message_id` after reconnecting (`READ`).

## Data Model

### SQLite (`tinder.db`, substituting PostgreSQL and Cassandra from §5.2)

- `users(user_id TEXT PK, name TEXT, bio TEXT, birth_date TEXT, gender TEXT, photos TEXT, last_active TEXT)` — index on `last_active`.
- `preferences(user_id TEXT PK REFERENCES users, min_age INTEGER, max_age INTEGER, gender_preference TEXT, max_distance_km INTEGER)` — separated from `users` as in §5.2.
- `swipes(swiper_id TEXT, swiped_id TEXT, action TEXT, created_at TEXT, PRIMARY KEY (swiper_id, swiped_id))` — preserves Cassandra's partition key (`swiper_id`) + clustering key (`swiped_id`) and latest-swipe upsert semantics.
- `matches(match_id TEXT PK, user_id_1 TEXT, user_id_2 TEXT, status TEXT, created_at TEXT, UNIQUE (user_id_1, user_id_2))` — always enforces `user_id_1 < user_id_2` for canonical uniqueness, with composite indexes on `(user_id_1, status)` and `(user_id_2, status)`.
- `messages(match_id TEXT, message_id TEXT, sender_id TEXT, content TEXT, created_at TEXT, PRIMARY KEY (match_id, message_id))` — preserves Cassandra's partition key (`match_id`) + chronological clustering key (`message_id`, ULID/timestamp-prefixed ID).

### Redis (`localhost:6379`)

- `user_locations` (GEO sorted set): `GEOADD` / `GEOSEARCH ... BYRADIUS <km> km WITHDIST ASC`.
- `profile:{user_id}` (String, JSON, TTL 300s): cached profile metadata, invalidated on profile update.
- `recs:{user_id}:{lat_bucket}:{lon_bucket}` (String, JSON, TTL 300s): cached recommendation list keyed by user and ~1 km coordinate bucket (`round(coord, 2)`).
- `already_swiped:{user_id}` (Set): target user IDs already swiped by `user_id`.
- `liked_by:{user_id}` (Set): pending right-swipes awaiting reciprocation; checked and updated in one atomic Lua script.
- `online_users` (Hash): `user_id -> gateway_instance_id` (`"1"` or `"2"`).
- `ws:gateway:{instance_id}` (Pub/Sub channel): targeted real-time event routing between services and WebSocket Gateway replicas.
- `push_queue:{user_id}` (List): offline push notifications queued when `online_users` has no active gateway entry.

## Scale-Down Mapping

| Dimension | Chapter (§2) | Demo / Experiment | Mechanism preserved |
|---|---|---|---|
| Total users | 50M (10M DAU) | 20–500 seeded users | Spatial spread across inside/outside radius + preference buckets |
| Search radius | 50 km | 50 km around San Francisco (`37.7749, -122.4194`, matching §6.1) | Exact Redis GEO distance filtering |
| Recommendation batch | 20–50 profiles | 5–20 profiles | Top-N ranking truncation |
| Profile / rec cache TTL | 5–10 min | 300s (env-configurable) | Cache hits vs misses + update invalidation |
| Peak swipe load | 35,000 QPS | 50–200 concurrent mutual-like pairs | Contention sufficient to reproduce the non-atomic race condition |
| WebSocket Gateways | Fleet of stateful servers | 2 replicas (`8501`, `8502`) | Cross-gateway routing (User A on gateway 1, User B on gateway 2) |

## Proposed Experiments

1. **`match_race` (§4.3, §6.2 — Atomic Lua Script vs Non-Atomic Check-Then-Write):** Fire 50 concurrent mutual right-swipe pairs (`A -> B` and `B -> A` simultaneously, identical seed) with `ATOMIC_MATCH=false` (separate `SISMEMBER` then `SADD`, reproducing §4.3's race) vs `ATOMIC_MATCH=true` (single Redis Lua script). Compare exact matches, missed matches, duplicate attempts, and p50/p95 latency in one table.
2. **`match_store` (§6.2 — Synchronous DB Check vs Redis-Based Match Detection):** Replay an identical seeded 200-swipe workload (50% right swipes) comparing Approach 1 (`INSERT` + reverse `SELECT` in SQLite) vs Approach 2 (Redis `liked_by` lookup). Compare average latency, p95 latency, and throughput.
3. **`discovery_cache` (§4.2, §6.1, §6.4 — Cold vs Warm Profile and Recommendation Caches):** Run an identical seeded batch of 100 discovery requests across 300 nearby users under three modes: uncached, warm profile cache only, and warm recommendation + profile caches. Compare average/p95 latency, SQLite read count, and cache hit rate.

## Assumptions and Out of Scope

- **Messaging ingress (§3.4 vs §4.4):** §3.4 defines `POST /matches/{match_id}/messages`, while §4.4's sequence diagram sends messages over WebSocket to `WebSocket Gateway`, which forwards to `Messaging Service`. Both share one path here: `WebSocket Gateway` forwards client WS chat frames via traced HTTP `POST /matches/{match_id}/messages`.
- **Match detection atomicity (§4.3 vs §6.2):** §4.3 calls for a single atomic `SETNX` or Lua script to prevent simultaneous mutual-like races, whereas §6.2's pseudocode illustrates separate `SISMEMBER` + `SREM`/`SADD` calls on `liked_by:{user}`. We use an atomic Lua script on `liked_by:{user}` as the default and toggle the separate calls in Experiment 1 (`match_race`) to expose the race.
- **Canonical match order (§5.2):** `matches` always stores the lexicographically smaller `user_id` in `user_id_1` with a `UNIQUE(user_id_1, user_id_2)` constraint.
- **Scoped out by the chapter (§1):** Premium features ("see who liked you", boost, unlimited swipes), video calls, advanced ML ranking models, group chat, and §7.1 follow-ups (ML bot detection, selfie verification, moderation/reporting queues, GDPR deletion).

## Left Out on Purpose

- JWT authentication and user-ID extraction from tokens (clients pass `user_id` directly).
- API Gateway rate limiting (`INCR swipes:<user>:<date>`), blocking/reporting tables, and fuzzy-location privacy rounding.
- Media Service pre-signed S3 upload URLs, multi-resolution photo resizing, and CDN edge proxies.
- Cursor pagination tokens (`cursor`), `next_refresh_at` scheduling, and swipe idempotency `409 Conflict` checks.
- 90-day swipe retention TTLs and Kafka write-behind durability pipeline (§6.2 Approach 3; chapter recommends Approach 2).
- Client delivery ACKs, message `read_at` timestamps, and notification deduplication tables.
- Auto-scaling, circuit breakers, graceful degradation toggles, DB read replicas (§6.4), browser UI, TLS, and automated retries.
