# Design Netflix: Prototype Design Map

## Source and Archetypes

Source: [design-netflix.pdf](design-netflix.pdf) (all 24 PDF pages, including Section 6 deep dives 6.1–6.4 and Section 7.1 follow-up).

- **Archetypes**: Media streaming and delivery + asynchronous processing + distributed infrastructure + search and ranking (personalization).
- **Core mechanism**: Make Netflix's separated write/metadata/streaming paths visible hop by hop — asynchronous multi-quality transcoding with proactive Open Connect edge pushing, parallel cached catalog and personalized recommendation assembly, atomic Redis concurrent stream limits, multi-factor CDN server selection, and adaptive bitrate segment playback directly from regional CDN edges.
- **Git workflow note**: Per user instruction, all work for this prototype is committed directly on `main` (no separate `sd/design-netflix` branch), staging only `media-streaming-and-delivery/design-netflix/`.

---

## Component Table

| Component | Chapter section | Fidelity | Implementation | Port(s) |
|---|---|---|---|---|
| Content Partner / Video Player | 4.1, 4.3, 6.1 | real | Python async HTTP clients (`clients/`); player tracks bandwidth & buffer for ABR | outbound |
| API Gateway | 4.2, 4.3, 4.4 | real | FastAPI process routing user metadata/control calls (`/catalog`, `/playback/*`, `/progress`) | 8000 |
| Upload Service | 4.1 | real | FastAPI process accepting partner raw uploads, writing raw object + `processing` metadata, enqueuing job | 8100 |
| Job Queue | 4.1 | real | Redis FIFO list (`netflix:transcoding`) consumed by competing workers | host 6391 (container 6379) |
| Transcoding Workers ×2 | 4.1, 6.1, 7.1 | real (pipeline) / simulated (encoding) | Two FastAPI/worker OS processes (`worker_1`, `worker_2`); split into 4s segments, create 4 bitrate variants, run simulated VMAF QA, write to origin, proactively push to edges | 8200, 8201 |
| Catalog Service | 3.1, 4.2 | real | FastAPI process using `asyncio.TaskGroup` to fetch Redis-cached metadata and personalized recommendations in parallel, then assemble home rows | 8300 |
| Recommendation Service | 4.2, 6.3 | real | FastAPI process reading Viewing History to build `Continue Watching`, `Because You Watched X` (content-based), and `Trending Now` (cold-start/popularity) rows | 8400 |
| Playback Service | 3.2, 3.3, 4.3, 6.2, 6.4 | real | FastAPI process enforcing subscription/region checks, atomic Redis Lua concurrent stream limits, multi-factor CDN server selection, heartbeats, progress, and session stop | 8500 |
| CDN Edge Servers ×2 (Open Connect Appliances) | 4.3, 6.2 | simulated | Two caching proxy OS processes (`edge_us_east`, `edge_us_west`) with distinct region/ISP attributes, independent in-memory caches, proactive push endpoint, and injected edge latency | 8600, 8601 |
| Origin Storage | 4.1, 4.3, 6.2 | substitute | Small FastAPI blob service backed by local SQLite `origin_storage.db` with injected origin transit latency | 8700 |
| Redis Cluster (Hot Metadata Cache + Active Sessions + Job Queue) | 4.2, 5.1, 5.2, 6.4 | real | Dedicated Docker Redis instance (`sessions:{user_id}` hash + Lua script + TTL, `content:meta:{content_id}` cache, `netflix:transcoding` queue) | host 6391 (container 6379) |
| Relational DB (Users, Profiles, Content) | 5.1, 5.2 | substitute | SQLite (`netflix.db`) preserving primary keys, foreign keys, subscription tiers, regional availability, and status state machine | embedded |
| Viewing History Store (Cassandra) | 5.1, 5.2 | substitute | SQLite table `viewing_history` with composite index `(profile_id, watched_at DESC, content_id)` preserving Cassandra partition + clustering order | embedded |
| DRM Service | 4.3 | skipped | Playback response includes static DRM metadata (`license_url`, `certificate_url`); no real Widevine/FairPlay encryption or separate license process | — |
| Search Service (Elasticsearch) | 3.4, 4.2, 5.1 | skipped | Chapter notes 80% of watches come from recommendations and has no search deep dive; skipped to focus budget on Netflix's deep-dive mechanisms | — |
| User Service | 4.2, 5.2 | skipped | Users and profiles are seeded in `netflix.db` (Basic/Standard/Premium tiers, adult & kids profiles); account CRUD is not a chapter deep dive | — |

Every running service exposes `GET /health`. `Makefile` uses `READABILITY_CHECK := ../../.agents/skills/sd-prototype-builder/assets/check_readability.py` to match the nested category folder path.

---

## Vocabulary

Python package root: `src/design_netflix/`.

| Chapter term | Code name |
|---|---|
| API Gateway | `api_gateway/app.py` |
| Upload Service | `upload_service/app.py` |
| Job Queue / transcoding job | `redis_store.py` (`netflix:transcoding`), `TranscodingJob` |
| Transcoding Workers | `transcoding_worker/app.py` (`worker_1`, `worker_2`) |
| Catalog Service | `catalog_service/app.py` |
| Recommendation Service | `recommendation_service/app.py` |
| Playback Service | `playback_service/app.py` |
| CDN Edge Server / Open Connect Appliance (OCA) | `cdn_edge/app.py` (`edge_us_east`, `edge_us_west`) |
| Origin Storage (Raw & Encoded) | `origin_storage/app.py`, `storage/` |
| Users / Profiles / Content Tables | `store.py` (`users`, `profiles`, `content`) |
| Viewing History Table | `store.py` (`viewing_history`) |
| Active Sessions (`sessions:{user_id}`) | `redis_store.py` (`sessions:{user_id}` Redis hash + Lua script) |
| Hot Metadata Cache | `redis_store.py` (`content:meta:{content_id}`) |
| Subscription Tier (`Basic`, `Standard`, `Premium`) | `SubscriptionTier` (`StrEnum`, limits 1 / 2 / 4) |
| Content Status (`processing`, `ready`) | `ContentStatus` (`StrEnum`) |
| Streaming Manifest (`manifest.mpd`) | `StreamingManifest`, `QualityVariant` |
| Video Segment (`480p`, `720p`, `1080p`, `4K`) | `encoded/{content_id}/{resolution}/segment_{n:03d}.ts` |
| Quality Assurance (VMAF score) | `verify_encoded_quality` (`vmaf_score >= 80`) |
| Proactive Caching (Open Connect push) | `push_segments_to_cdn_edges` → `cdn_edge: store_pushed_object` |
| CDN Server Selection | `select_optimal_cdn_servers` |
| Adaptive Bitrate (ABR) Player | `clients/player.py` (`select_next_quality`, `play_stream`) |
| Catalog Row (`Continue Watching`, `Because You Watched ...`, `Trending Now`) | `CatalogRow`, `CatalogItem`, `CatalogResponse` |
| Playback Response / DRM Info | `PlaybackResponse`, `DrmInfo` |
| Watch Progress / Heartbeat | `ProgressUpdate` |
| Propagated Trace | `tracing.py` (unchanged), `TraceContext`, `TraceEnvelope[TranscodingJob]` |

---

## Flows and Step Map

Flows are listed in the chapter's introduction order (4.1 → 4.2 → 4.3 → 6.4). Build order follows the same producer-first sequence: **1. Ingestion → 2. Discovery → 3. Streaming → 4. Progress & Concurrent Stream Limits**.

### Flow 1: Content Ingestion & Transcoding Pipeline (Sections 4.1, 7.1)

| Step | Chapter step & hop | Function |
|---|---|---|
| 1.1 | Upload: partner → `upload_service` → `origin_storage` (store raw video) | `upload_service/app.py`: `upload_raw_video`, `store_raw_video` → `origin_storage/app.py`: `put_storage_object` |
| 1.2 | Job creation: `upload_service` records `processing` metadata in Content DB and enqueues job on Redis `netflix:transcoding` | `upload_service/app.py`: `record_processing_content`, `enqueue_transcoding_job` |
| 1.3 | Dequeue & read raw: Redis queue → `transcoding_worker` → `origin_storage` | `transcoding_worker/app.py`: `dequeue_transcoding_job`, `read_raw_video` → `origin_storage/app.py`: `get_storage_object` |
| 1.4 | Chunking & parallel encoding: split into 4s segments, encode 480p/720p/1080p/4K variants, generate `manifest.mpd` | `transcoding_worker/app.py`: `encode_video_variants` |
| 1.5 | Quality checks (QA): verify expected variants exist and simulated VMAF score ≥ 80 | `transcoding_worker/app.py`: `verify_encoded_quality` |
| 1.6 | Distribution: store encoded segments & manifest in `origin_storage`; if `proactive_push`, push segments to `cdn_edge` nodes | `transcoding_worker/app.py`: `store_encoded_assets`, `push_segments_to_cdn_edges` → `cdn_edge/app.py`: `store_pushed_object` |
| 1.7 | Metadata update: `transcoding_worker` marks title `ready` in Content DB | `transcoding_worker/app.py`: `mark_content_ready` |

### Flow 2: Content Discovery & Personalized Catalog (Sections 3.1, 4.2, 6.3)

| Step | Chapter step & hop | Function |
|---|---|---|
| 2.1 | Routing & profile context: client → `api_gateway` → `catalog_service` (`GET /catalog`) | `api_gateway/app.py`: `forward_user_request` |
| 2.2 | Parallel fetching: `catalog_service` runs metadata fetch and recommendation fetch concurrently via `asyncio.TaskGroup` | `catalog_service/app.py`: `get_content_catalog`, `fetch_catalog_inputs_in_parallel` |
| 2.3 | Hot metadata cache-aside: `catalog_service` checks Redis (`CACHE_HIT`/`CACHE_MISS`), reads Content DB on miss, populates Redis | `catalog_service/app.py`: `load_ready_content_metadata` |
| 2.4 | Recommendation generation: `catalog_service` → `recommendation_service` reads Viewing History (`watched_at DESC`) & Profile (`is_kids_profile`), produces `Continue Watching`, `Because You Watched X`, and `Trending Now` rows | `recommendation_service/app.py`: `generate_recommendations`, `build_personalized_rows` |
| 2.5 | Assembly: `catalog_service` combines recommendation rows with cached metadata and `progress_percent` | `catalog_service/app.py`: `assemble_catalog_rows` |

### Flow 3: Video Streaming, CDN Selection & Adaptive Bitrate (Sections 3.2, 4.3, 6.1, 6.2)

| Step | Chapter step & hop | Function |
|---|---|---|
| 3.1 | Playback request: client → `api_gateway` → `playback_service` (`GET /playback/{content_id}`) | `api_gateway/app.py`: `forward_user_request` |
| 3.2 | Authorization: `playback_service` checks subscription, `available_regions`, and concurrent stream limit in Redis (`sessions:{user_id}`) | `playback_service/app.py`: `authorize_playback`, `enforce_concurrent_stream_limit` |
| 3.3 | CDN server selection: `playback_service` queries `cdn_edge` status endpoints and scores edges by region proximity, ISP topology, load, and cached availability | `playback_service/app.py`: `select_optimal_cdn_servers` → `cdn_edge/app.py`: `report_edge_status` |
| 3.4 | Manifest & resume info: `playback_service` reads `resume_position_seconds` from Viewing History and returns manifest URL, ranked `cdn_servers`, DRM info, and `session_id` | `playback_service/app.py`: `get_video_playback`, `load_resume_position` |
| 3.5 | Direct edge manifest & segment delivery: player → top `cdn_edge` (`CACHE_HIT` serves directly; `CACHE_MISS` fetches from `origin_storage`, caches locally, then delivers) | `cdn_edge/app.py`: `serve_cached_content`, `fetch_from_origin` → `origin_storage/app.py`: `get_storage_object` |
| 3.6 | Adaptive bitrate loop: player measures segment throughput and buffer level, choosing 480p/720p/1080p/4K with conservative 720p start and hysteresis | `clients/player.py`: `fetch_manifest`, `select_next_quality`, `play_stream` |

### Flow 4: Watch Progress, Heartbeats & Concurrent Stream Limits (Sections 3.3, 6.4)

| Step | Chapter step & hop | Function |
|---|---|---|
| 4.1 | Progress & heartbeat: client → `api_gateway` → `playback_service` (`POST /progress`) writes Viewing History (`watched_at`, `progress_seconds`, `completed`) and refreshes `last_heartbeat` + TTL in Redis `sessions:{user_id}` | `playback_service/app.py`: `update_watch_progress`, `record_viewing_history`, `refresh_session_heartbeat` |
| 4.2 | Limit enforcement & device switch: same `device_id` updates existing hash field; new `device_id` over tier limit gets HTTP `429` (`REJECT`) listing active devices | `playback_service/app.py`: `enforce_concurrent_stream_limit` |
| 4.3 | Session end: client → `api_gateway` → `playback_service` (`POST /playback/stop`) removes `device_id` from `sessions:{user_id}` immediately | `playback_service/app.py`: `stop_playback_session` |
| 4.4 | Crash recovery via TTL: stopped heartbeats allow Redis TTL to expire and free the slot automatically | `redis_store.py` (TTL on `sessions:{user_id}`, demonstrated in `clients/demo_limits.py`) |

---

## Data Model

| Store | Schema / Key Pattern | Ordering, Partitioning & Uniqueness Semantics |
|---|---|---|
| SQLite `users` | `user_id TEXT PK, subscription_tier TEXT, region TEXT` | Unique account ID; tier maps to stream limit (`Basic=1`, `Standard=2`, `Premium=4`). |
| SQLite `profiles` | `profile_id TEXT PK, user_id TEXT FK, name TEXT, is_kids_profile INTEGER` | Up to 5 independent profiles per account; `is_kids_profile` filters mature titles (`TV-MA`, `R`). |
| SQLite `content` | `content_id TEXT PK, title TEXT, genre TEXT, duration_seconds INTEGER, maturity_rating TEXT, available_regions TEXT (JSON), status TEXT, manifest_url TEXT, popularity INTEGER` | State machine `processing → ready`; `available_regions` enforces geo-licensing. |
| SQLite `viewing_history` | `profile_id TEXT, content_id TEXT, watched_at INTEGER, progress_seconds INTEGER, completed INTEGER, PRIMARY KEY (profile_id, content_id)` | Composite index `idx_viewing_history_recent(profile_id, watched_at DESC, content_id)` preserves Cassandra's partition key `profile_id` and clustering key `(watched_at DESC, content_id)`. |
| Redis `netflix:transcoding` | List of JSON `TraceEnvelope[TranscodingJob]` | FIFO queue (`RPUSH` / `BLPOP`) across competing transcoding worker processes. |
| Redis `content:meta:{content_id}` | String (JSON `ContentMetadata`), TTL 300s | Hot metadata cache-aside for Catalog Service; `?cache=false` bypasses cache for experiments. |
| Redis `sessions:{user_id}` | Hash `device_id -> JSON {session_id, content_id, profile_id, started_at, last_heartbeat}`, TTL configurable (default 300s; short TTL e.g. 2s in crash demo) | Atomic Lua script checks `HEXISTS` (update in place) or `HLEN < limit` before `HSET` + `EXPIRE`; returns `LIMIT_EXCEEDED` when full. |
| SQLite `origin_storage.db` (`origin_objects`) | `raw/{content_id}.raw`, `encoded/{content_id}/manifest.mpd`, `encoded/{content_id}/{resolution}/segment_{n:03d}.ts` | Immutable encoded segment keys separate from temporary raw uploads. |
| CDN Edge in-memory cache | `dict[str, bytes]` per edge process + `cached_content_ids: set[str]` | Independent cache state per regional OCA; populated via proactive push or lazy miss fill. |

---

## Scale-Down Mapping

| Chapter number | Demo number | Ratio / Property Preserved |
|---|---|---|
| 200M users, 10M concurrent streams | Seeded accounts (Basic=1, Standard=2, Premium=4) + multi-profile households | Tiered concurrent stream limits & independent per-profile histories |
| 15,000 titles, 45 min avg | 6 seeded catalog titles + newly ingested titles, 32s demo duration (8 × 4s segments) | Multi-genre recommendations, kids filtering, and 4s segment boundaries |
| 100 GB raw ProRes master | 64 KiB synthetic raw payload | Fast local transfer while preserving raw → segmented/encoded expansion |
| 480p (800 kbps), 720p (1.5 Mbps), 1080p (5 Mbps), 4K (15 Mbps) | Same labels & exact relative bitrate ratios, scaled bytes per 4s segment (4 KiB / 8 KiB / 24 KiB / 72 KiB) | Exact ~1 : 2 : 6 : 18 segment-size ladder for ABR decisions |
| 4-second video segments | 8 segments × 4s each (`segment_001.ts` .. `segment_008.ts`) | Switching quality cleanly on 4s keyframe boundaries |
| Global Open Connect OCAs inside ISPs | 2 edge processes (`edge_us_east` on `comcast`, `edge_us_west` on `att`) | Region + ISP topology + load + cache-availability scoring |
| 200ms origin RTT vs 20ms edge RTT | 80ms injected `origin_storage` read latency vs 5ms `cdn_edge` hit latency | 16× edge-vs-origin latency advantage clearly visible in traces |
| 30s heartbeat, 5 min session TTL | 300s default TTL (overridable to 2s via `SESSION_TTL_SECONDS` for crash expiry demo) | Crash cleanup via TTL without waiting 5 real minutes |

---

## Proposed Experiments

1. **`concurrent_stream_race` (Section 6.4)**: Launch simultaneous playback requests from 6 devices on a Standard account (limit=2) with **non-atomic check-then-set** (`HLEN` then `HSET`) vs **atomic Redis Lua script**. Compares admitted streams (limit violations), rejected count, and p95 authorization latency.
2. **`proactive_vs_lazy_cdn` (Sections 4.1.5, 6.2)**: Ingest a new release with **lazy pull** vs **Open Connect proactive edge push**, then run an identical burst of regional viewer segment requests across both edges. Compares cache hit ratio, origin requests/bytes, first-viewer startup latency, and p95 segment latency.
3. **`adaptive_bitrate` (Section 6.1)**: Stream identical segments over a fluctuating bandwidth schedule (high → sharp drop → recovery) using **fixed 4K** vs **ABR (720p start, buffer thresholds, hysteresis)**. Compares modeled rebuffering stalls, total playback duration, quality switches, and mean bitrate.
4. **`catalog_metadata_cache` (Sections 4.2.5, 5.1)**: Run identical home-page `GET /catalog` traffic across profiles with **Redis hot metadata cache disabled** vs **enabled**. Compares cache hit ratio, Content DB read count, and median/p95 catalog assembly latency.

---

## Assumptions and Out of Scope

- **Ambiguities resolved from the chapter**:
  - Section 2.2 lists 480p=1 Mbps / 720p=3 Mbps while Section 6.1 lists 480p=800 kbps / 720p=1.5 Mbps / 1080p=5 Mbps / 4K=15 Mbps, and Section 7.1 adds H.265/HDR variants. We adopt Section 6.1's 4-tier ladder (`480p`, `720p`, `1080p`, `4K`) since ABR directly uses it.
  - Section 3.3 describes `POST /progress` as fire-and-forget watch progress while Section 6.4 describes 30s heartbeats updating `last_heartbeat`. We combine them in `POST /progress` (updating both Viewing History and Redis session `last_heartbeat` + TTL) to mirror how active players report playback state.
  - Section 5.2 defines `sessions:{user_id}` with a hash-level 5-minute TTL refreshed on every write; note that in a real multi-device account, one active device refreshing the hash TTL would keep a crashed second device's field alive unless per-field `last_heartbeat` staleness is also checked. In our prototype we store `last_heartbeat` in each field and check staleness (`now - last_heartbeat > session_ttl`) alongside hash TTL so a single crashed device on a multi-device account still releases its slot cleanly.
- **Explicitly scoped out by the chapter**: Live streaming, offline downloads, deep ML model training/embeddings (high-level content-based + collaborative/popularity rows only), and end-user video uploads.

---

## Left Out on Purpose

Production concerns not taught by this chapter and intentionally omitted to preserve readability and the 600-line package budget:

- Real JWT authentication, OAuth, password hashing, TLS termination, and API Gateway rate limiting
- Real Widevine / FairPlay / PlayReady DRM key exchange and segment encryption
- Real FFmpeg video decoding/encoding, per-title complexity ML analysis, and actual DASH MPD XML / MPEG-TS binary muxing
- Pagination cursors (`page_token`), full-text Elasticsearch search, and account/profile CRUD endpoints
- Cache eviction policies (LRU size bounds) and cache invalidation/coherence protocols across edges
- Database sharding, read replicas, multi-region origin replication, Kubernetes autoscaling, and spot-instance checkpointing
- Generic HTTP retry middleware, dead-letter queues, circuit breakers, distributed locks beyond the Redis Lua stream limiter, and stats/metrics endpoints
