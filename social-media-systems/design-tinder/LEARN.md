# Design Tinder — Learning Walkthrough

A runnable local prototype for **Design Tinder** (`design-tinder.pdf`). Every service runs as its own OS process with hop-by-hop tracing across real Redis (`GEO`, caches, sets, atomic Lua, `online_users` hash, Pub/Sub, push queues) and SQLite (substituting PostgreSQL and Cassandra with matching partition/clustering keys and unique constraints).

## 0. Start the Stack

From `design-tinder/`:

```bash
make up-bg
```

This starts Docker Redis (`:6379`) plus 7 Python processes via `honcho`:

- `profile_service` (`:8000`)
- `recommendation_service` (`:8100`)
- `swipe_service` (`:8200`)
- `messaging_service` (`:8300`)
- `notification_service` (`:8400`)
- `websocket_gateway` ×2 (`:8501` as `#1`, `:8502` as `#2`)

> Use `make up` in a separate terminal if you prefer watching live traces stream across processes in real time. Always finish with `make down` to stop all services and remove the Redis container.

---

## 1. Flow 1 — Profile Management (§3.1, §4.1, §6.4)

```bash
make demo-profile
```

**What to look for in the trace:**
- `WRITE users+preferences (user_id=u_alex)` — relational metadata and matching preferences persisted in separate tables (§5.2).
- `WRITE GEOADD user_locations (u_alex)` — coordinates indexed into Redis GEO so nearby search is sub-millisecond (§6.1).
- `STATE invalidate profile:u_alex (evicted=0)` — cache invalidation hook so profile edits never leave stale cards in Redis (§6.4).

---

## 2. Flow 2 — Location-Based Discovery (§3.2, §4.2, §6.1)

```bash
make demo-discovery
```

Seeds four users (Alex and Jordan in SF, a user in LA outside 50 km, and a nearby user outside Alex's age preference), then issues two identical `GET /recommendations` requests.

**What to look for in the trace:**
- **Trace 2a (cold):**
  - `CACHE_MISS recs:u_alex:37.77:-122.42` — no cached recommendation batch for this ~1 km coordinate bucket.
  - `READ GEOSEARCH user_locations (50km -> 2 users)` — LA user is eliminated immediately by Redis GEO.
  - `READ SMEMBERS already_swiped:u_alex (0 swiped)` — fast Redis set exclusion before profile hydration.
  - `CACHE_MISS profile cache (2 misses)` → `READ users batch` → `WRITE populate profile cache` — cache-aside hydration.
  - `STATE filter+rank (2 -> 1 cards)` — mutual age/gender filtering drops `u_wrong_age`, leaving only Jordan (`distance_km: 2.28`).
  - `WRITE recs:u_alex:37.77:-122.42 (1 cards)` — caches the ranked batch with TTL.
- **Trace 2b (warm):**
  - `CACHE_HIT recs:u_alex:37.77:-122.42` — returns in ~1 ms without touching Redis GEO or SQLite.

---

## 3. Flow 3 — Swiping, Atomic Match Detection & Real-Time Notifications (§3.3, §4.3, §6.2, §6.3)

```bash
make demo-matching
```

Connects `u_alex` to `websocket_gateway#1` (`:8501`) and `u_jordan` to `websocket_gateway#2` (`:8502`), while leaving `u_sam_offline` disconnected.

**What to look for in the trace:**
- **Trace 3a (first right swipe `u_alex -> u_jordan`):**
  - `LOCK atomic lua liked_by (match=False)` — no reverse like yet, so the Lua script atomically inserts `u_alex` into `liked_by:u_jordan`.
- **Trace 3b (reciprocal swipe `u_jordan -> u_alex`):**
  - `LOCK atomic lua liked_by (match=True)` — Lua script finds `u_alex` in `liked_by:u_jordan`, removes it, and signals an exact-once match.
  - `WRITE matches (m_...: u_alex+u_jordan)` — canonical ordering (`user_id_1 < user_id_2`, §5.2).
  - `notification_service#1` looks up `HGET online_users` for each user, publishes to `ws:gateway:1` for Alex and `ws:gateway:2` for Jordan.
  - Both `websocket_gateway#1` and `websocket_gateway#2` log `CONSUME` → `DELIVER WS -> ...`.
- **Trace 3c (match with offline user `u_sam_offline`):**
  - Alex gets instant WebSocket delivery on `gateway#1`.
  - Sam resolves to `offline`, triggering `ENQUEUE push_queue:u_sam_offline` and `DELIVER simulated APNs/FCM push`.

---

## 4. Flow 4 — 1-on-1 Cross-Gateway Messaging & Offline Catch-Up (§3.4, §4.4, §6.3)

```bash
make demo-messaging
```

**What to look for in the trace:**
- **Trace 4a (online cross-gateway chat):** `u_chat_a` sends a WebSocket frame to `websocket_gateway#1` → HTTP `POST /matches/{match_id}/messages` to `messaging_service#1` → `READ matches` (validation) → `WRITE messages` (persisted before delivery) → `HGET online_users u_chat_b -> 2` → `PUBLISH ws:gateway:2` → `websocket_gateway#2 CONSUME` → `DELIVER WS -> u_chat_b`.
- **Trace 4b (offline recipient + catch-up):** after `u_chat_b` disconnects (`HDEL online_users`), `messaging_service#1` sees `offline`, calls `notification_service#1` to enqueue a push notification (`status="sent"`), and `GET /matches/{match_id}/messages` reads all 2 chronological rows on reconnect.
- **Trace 4c (unmatched stranger):** `u_stranger` attempts to message the match → `REJECT sender u_stranger not matched` (`403 Forbidden`).

Run all four demos back to back anytime:

```bash
make demo
```

Inspect any individual trace ID from `logs/*.jsonl`:

```bash
make trace TRACE=<8-char-trace-id>
```

---

## 5. Experiments (Chapter Tradeoffs Live)

With the stack running (`make up-bg`):

### Experiment 1 — Atomic Lua vs Non-Atomic Match Race (§4.3, §6.2)

```bash
make exp-match_race
```

Fires 40 concurrent mutual right-swipe pairs (`A -> B` and `B -> A` simultaneously). Watch `naive` (separate `SISMEMBER` + `SADD`) miss nearly every match (`missed=40, exact=0`) while `atomic` (single Redis Lua script) detects `40/40` exact-once matches with zero duplicates.

### Experiment 2 — Synchronous DB Check vs Redis Match Detection (§6.2)

```bash
make exp-match_store
```

Replays an identical seeded 160-swipe workload (22 mutual matches) through Approach 1 (`db_check`: `INSERT` + reverse `SELECT` on `swipes`) vs Approach 2 (`redis_atomic`: in-memory Redis `liked_by` lookup). Compare average latency and throughput.

### Experiment 3 — Cold vs Warm Profile & Recommendation Caches (§4.2, §6.1, §6.4)

```bash
make exp-discovery_cache
```

Seeds 80 SF-area users and runs an identical 60-query discovery stream across three modes (`none`, `profile`, `full`). Watch `db_reads` drop from `60` → `2` → `0` and average latency drop by more than 2×.

---

## 6. Things to Try

1. **Trigger real profile cache eviction:** Run `make demo-discovery` (populating `profile:u_jordan`), then `PUT /users/u_jordan/profile` via `curl` and check `make trace TRACE=...` — `invalidate profile:u_jordan` changes from `(evicted=0)` to `(evicted=1)`.
2. **Watch location-bucket cache invalidation:** Call `GET /recommendations` twice for `u_alex` at `37.7749, -122.4194` (second call is `CACHE_HIT`), then shift latitude to `37.7949` (~2 km north) — the bucket key changes to `recs:u_alex:37.79:-122.42`, causing a fresh `GEOSEARCH` while still getting `CACHE_HIT` on `profile:*`.
3. **Stress the match race window:** Edit the `await asyncio.sleep(0.005)` in `src/design_tinder/realtime_broker.py` (`check_or_store_like_naive`) to `0.0001` and run `uv run python experiments/match_race.py --pairs 100` to see how even a sub-millisecond gap still drops matches under concurrent traffic.
4. **Watch TTL expiry in discovery:** Restart with `TINDER_REC_CACHE_TTL_SEC=2`, run `make demo-discovery`, wait 3 seconds, and run again — `recs:*` expires and falls back to Redis GEO while `profile:*` (300s TTL) serves warm cache hits.
5. **Kill a WebSocket Gateway replica:** While `make up` is running, kill `websocket_gateway_2` (`pkill -f "port 8502"`) and observe how `online_users` behaves when a gateway crashes without running its `finally` cleanup (`HDEL`), demonstrating why production systems pair connection registries with heartbeats and key TTLs (§6.3).

When finished, clean up everything:

```bash
make down
```
