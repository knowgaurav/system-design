# Live comments — design map

**Status:** Phase 1 proposal. No application changes yet; implementation requires
approval at this gate.

**Source:** `notes.pdf`, including fanout optimizations and stream playback.
Section numbers below use chapter titles where the PDF repeats numbering.

**Archetype:** real-time communication. Make one comment visibly cross a real
broker into separate SSE gateway processes, then demonstrate ordering,
reconnect catch-up, batching, and time-aligned playback.

## 1. Scope and fidelity

Extend this problem folder, not the WhatsApp prototype. The existing runnable
example is preserved in the baseline commit. The replacement remains a learning
prototype: no frontend, test suite, production deployment, or unnecessary
reliability framework. Target a few hundred lines of application code, excluding
the supplied tracing template and client/experiment scripts. If a flow exceeds
that scope, propose a cut at its gate rather than expanding it silently.

| Component | Chapter section | Fidelity | Implementation | Port(s) |
|---|---|---|---|---|
| Comment/playback service | Write API; Posting a Comment; Stream Playback | real | One async FastAPI process, HTTP ingestion and playback, sole owner of the SQLite connection | 8000 |
| Comment history | Database Design | substitute | SQLite via `aiosqlite`; stream/time/ID indexes preserve partitioned chronological reads | Embedded; no port |
| Central durable event bus | Tiered Fanout | substitute | One Redis Stream, `comments:ingest`, in a Docker Compose Redis container in place of Kafka / managed Pub/Sub; retained entries for regional readers | Redis 6379 |
| Regional relays ×2 | Geo-Distributed Gateways; Tiered Fanout | real | Separate US/EU processes independently `XREAD` the central stream and `PUBLISH` regional stream topics | Health 8201, 8202 |
| Regional topic brokers | Messaging Layer; Topic-Based Subscription | real | Redis Pub/Sub; US/EU channel namespaces in the same Docker Compose Redis container | Shared Redis 6379 |
| Regions and network distance | Geo-Distributed Gateways | simulated | Distinct relay/gateway process groups, optional injected relay delay; not separate datacenters or Redis clusters | No additional ports |
| SSE gateways ×3 | Read API; Receiving a Comment | real | Separate FastAPI processes: `us-1`, `us-2`, `eu-1`; per-stream subscriber map and bounded viewer buffers | 8101, 8102, 8103 |
| Topic lifecycle and batching | Fanout Optimization | real | First viewer subscribes, last viewer unsubscribes; bounded count/time batches on persistent SSE connections | Gateway ports |
| Demo viewers and producers | API Design | real | Async `httpx` Python clients under `clients/`; no browser/UI | Ephemeral client ports |
| Load balancer and geo-DNS | High-Level Design; Geo-Distributed Gateways | skipped | Clients select gateway URLs explicitly to expose routing | — |
| Cold archival tier | Database and Messaging Layer Design | skipped | Playback stays in indexed SQLite; no object-store infrastructure | — |
| Authentication, rate limits, moderation, replies, reactions | Clarifying Requirements; API Design | skipped | Fixed demo identities; no authentication, TLS, spam filtering, or product features | — |

Using real Redis is intentional: subscription lifecycle, dropped Pub/Sub messages,
independent subscribers, and cross-process fanout are the lesson. SQLite is a
substitute because Cassandra cluster operations are not the lesson. One local
Redis instance keeps setup small, but does **not** demonstrate independent
regional broker failure or geographic replication.

Every Python service has its own `/health`, port, Procfile entry, and `INSTANCE_ID`.
No service-to-service hop uses a direct Python call. Embedded database operations
are local to the comment service; gateways reach history through HTTP.

**User overrides to the skill:** use **Python 3.12 only**, not 3.13. Run every
infrastructure service in **Docker Compose**, never as a host-installed daemon.
Python application services and clients run locally through `uv` and `honcho`.
SQLite remains an embedded library/file, not a separate infrastructure service.
Redis is the only infrastructure service planned; any infrastructure added later
must also be containerized.

## 2. Core flows, in build order

### Flow 1 — posting a comment

Chapter: Write API; Posting a Comment; Database Design.

1. A Python client creates a sampled trace and sends
   `POST /v1/streams/{stream_id}/comments` to port 8000.
2. The service validates a Pydantic request, assigns server time and a comment ID,
   and commits the comment to SQLite. Client timestamps do not determine ordering.
3. The service sends the comment in `TraceEnvelope[Comment]` to the real Redis
   Stream `comments:ingest` using `XADD`.
4. After the database commit and Redis acknowledgement, the service returns `202`
   with the comment identity and relative playback offset.
5. `clients/demo_post.py` prints the trace across client, HTTP handling, database
   write, and Redis publish. The demo also inspects the stored comment and stream
   entry so acceptance is not confused with viewer delivery.

Phase 2 implements **only this flow**. Its Procfile initially runs the comment
service; `docker-compose.yml` runs Redis. Later flows add application processes
and their health URLs to the Procfile and Makefile.

### Flow 2 — receiving, regional fanout, and batching

Chapter: Read API; Receiving a Comment; Fanout Optimization.

1. Viewers open real SSE connections to different gateway processes. Use multiple
   viewers on `us-1`, plus viewers on `us-2` and `eu-1`, and an unrelated stream.
2. Each gateway subscribes to `comments:{region}:{stream_id}` when its first viewer
   joins that stream; subsequent local viewers share that broker subscription.
3. A producer runs Flow 1. Both regional relays independently read the central
   stream; they do not divide its entries between regions.
4. Each relay republishes a traced comment to its regional stream topic. Only
   gateways subscribed to that stream consume it.
5. Gateways enqueue for local viewers, aggregate deliveries in trace output, and
   emit SSE batches using a configurable window, default 100 ms, and count cap.
6. Python clients log receipt with the original comment trace context. A viewer
   watching an unrelated stream gets no comment.
7. Disconnecting the last viewer removes the gateway's regional topic subscription.

### Flow 3 — reconnect and durable catch-up

Chapter: Read API (`Last-Event-ID`); Database Design.

1. A viewer receives an event and saves its cursor, then disconnects.
2. The producer posts more comments. They persist even if no gateway is listening
   to that stream's Pub/Sub channel.
3. The viewer reconnects, possibly to another gateway, with `Last-Event-ID`.
4. The gateway first establishes its Redis subscription, then makes a traced HTTP
   history request to the comment service for a database high-water cursor.
5. The service reads a bounded page after the saved cursor through that mark.
   The gateway sends replay pages, then buffered live comments, suppressing overlap.
6. The client displays recovered IDs and the merged trace. Queue overflow closes
   the stream with a reconnect instruction instead of allowing unbounded memory.

The explicit client reconnect is part of the chapter's mechanism, not a generic
retry subsystem. No automatic production retry/backoff framework is planned.

### Flow 4 — time-aligned playback

Chapter: Stream Playback.

1. The Python client requests
   `GET /v1/streams/{stream_id}/comments?start_time=900&duration=180&limit=20`.
2. The service translates relative seconds into a half-open offset window,
   reads a bounded chronological page, and returns comments with `offset_ms`.
3. If the page is full and more results exist, the client follows its pagination
   token with the same window. Only after exhausting that window does it advance
   `next_start_time`.
4. A Python playback-clock simulation prints when each comment becomes due.
   Pause stops that clock; seek discards the buffered window and requests another.
   There is no video or UI.

## 3. Data model and ordering

New prototype data lives in `prototype.db`. Existing `comments.db` / `demo.db`
files are not overwritten or silently migrated.

| Structure | Keys and important fields | Access pattern |
|---|---|---|
| `streams` | `stream_id PRIMARY KEY`, `started_at_ns` | Resolve the original stream timeline |
| `comments` | `PRIMARY KEY(stream_id, created_at_ns, comment_id)`; user ID, username, text, `offset_ms`, `trace_id`, `origin_ts_ns`, `sampled` | A stream partition, ordered by server time with a unique tie-breaker |
| Playback index | `(stream_id, offset_ms, created_at_ns, comment_id)` | Bounded time-window reads without `OFFSET` pagination |
| `comments:ingest` | Redis Stream ID; serialized `TraceEnvelope[Comment]` | Every regional relay reads every accepted event |
| `comments:us:{stream_id}` / `comments:eu:{stream_id}` | Redis Pub/Sub channels carrying the same envelope | Broadcast once per subscribed gateway, then fan out locally |
| Gateway viewer map | `stream_id -> connected viewer buffers` | Shared upstream subscription; bounded memory per viewer |

The chapter uses time/time-UUID ordering. Use server-assigned nanosecond time plus
a UUID tie-breaker in the substitute; do not use client time, a timestamp alone,
or a Redis Stream ID as the playback key. An opaque cursor encodes the stream and
`(created_at_ns, comment_id)`; playback tokens also bind the requested window.

One comment-service writer establishes chronological insert order for this local
prototype. Generate nondecreasing server timestamps inside the serialized write
section, and publish in that same order. This is **not** a global ordering service
or a claim about multiple writers in different regions. Playback is persisted
chronology; live delivery is the chapter's approximately chronological stream.

Each regional relay maintains its own central-stream position. Initial positions
and restart behavior must be explicit in the demo; Pub/Sub never supplies replay.
Use one independent regional reader per region, not one shared consumer group
that would send different comments to different regions. Persistent relay
checkpoints and duplicate replay across relay restarts are deferred unless needed
for an approved experiment.

## 4. Scale-down mapping

| Chapter assumption | Local mapping | What is preserved |
|---|---|---|
| 5,000,000 concurrent viewers | 200 viewers in the load experiment; 6 in the narrated fanout demo | Broadcast amplification; multiple viewers per gateway |
| 1% active commenters = 50,000 | 2 active commenters among 200 viewers | Active-to-passive ratio in the load experiment |
| One comment / active user / 10 seconds | Same baseline interval; fixed bursts for batching experiments | Comparable baseline ratio; identical burst input for comparisons |
| 5,000 incoming comments/second | 0.2/second at the scaled baseline | Viewer/commenter assumptions stay internally consistent |
| 25 billion deliveries/second if all watch one stream | 40/second at the scaled baseline | Ingress multiplied by the hot stream's audience |
| Hundreds/thousands of gateway machines | 3 separate gateway processes across 2 regional groups | Fanout has real process boundaries and independently stoppable replicas |
| Under 500 ms publish-to-delivery target | Report measured end-to-end and per-hop latency | Measurement, not an unverified capacity/latency claim |
| 100–200 ms batching | Compare 0 ms with 100 ms under the same burst input | Event-frame overhead versus added delivery latency |

Keep a second stream in the topic-routing experiment to expose irrelevant traffic.
The original 150-byte payload assumption is not reproduced by JSON plus trace
metadata. Report actual message/frame counts; do not extrapolate production
bandwidth from this prototype.

## 5. Proposed experiments — approval required

All experiments use the same fixed seed and identical schedules/payloads for
both sides of a comparison, then print one before/after table.

| Experiment | Comparison | Observe |
|---|---|---|
| `topic_filtering` | Gateways subscribe to all regional stream topics versus only streams with local viewers | Broker messages consumed, irrelevant messages dropped, comments delivered |
| `batching` | `BATCH_WINDOW_MS=0` versus `100` on the same burst | SSE frame count, comments delivered, p50/p95 latency |
| `reconnect` | Live-only reconnection versus `Last-Event-ID` catch-up after the same controlled outage | Missed and duplicate IDs, recovered comments, catch-up time |

The flow demos show one trace at a time; these experiments quantify tradeoffs.
No broad automated test suite is proposed.

## 6. Trace and tooling contract

- Scaffold with `uv init --python 3.12`, async FastAPI lifespan, Pydantic v2/settings,
  `httpx`, `aiosqlite`, and `redis.asyncio`. Add `ruff`, strict `pyright`, and `honcho`.
  Pin `.python-version` to `3.12` and `requires-python` to `>=3.12,<3.13`; resolve
  dependency versions compatible with Python 3.12 and inspect installed APIs before
  use. Do not install or select Python 3.13 for this problem.
- Define Redis only in `docker-compose.yml`, with a health check, append-only
  persistence, a named data volume, and host port binding `127.0.0.1:6379:6379`.
  Local Python services connect to `redis://127.0.0.1:6379`. `make up-bg` starts
  Compose infrastructure before the Procfile application processes; `make down`
  stops both. Do not install or start native Redis.
- Copy the supplied tracing and Makefile templates. Keep the existing folder slug
  `design-live-comments` and use package `design_live_comments` under `src/`.
- Every network payload is a typed Pydantic model. HTTP headers, broker envelopes,
  and SSE data propagate trace identity and origin timestamp exactly as specified
  in `references/tracing-conventions.md`. No service uses ad hoc `print` output.
- Every hop logs an existing event: `RECV`, `SEND`, `WRITE`, `READ`, `PUBLISH`,
  `CONSUME`, `CALL`, `DELIVER`, `STATE`, or the appropriate failure event. No new
  event vocabulary is needed. Console lines carry elapsed time; per-process JSONL
  files under `logs/` support merged `make trace` output.
- `make up-bg` must report every currently implemented service healthy;
  `make demo` runs completed flow clients in order; `make check` runs Ruff and
  strict Pyright; `make down` leaves no prototype services running.
- Update the README when the runnable interface changes. Write `LEARN.md` only
  after the flow/experiment gates, per the skill. Replace legacy entry points only
  as the corresponding working flow becomes available.

## 7. Assumptions, limitations, and setup blockers

1. **202 ambiguity:** the PDF both requires durable accepted comments and describes
   asynchronous persistence/publish after acceptance. Keep SQLite commit before
   acknowledgement, then await the central Redis append. These two writes are
   not atomic: if publishing fails after commit, the request fails but the row
   remains. If the service crashes between them, live fanout can miss that row;
   reconnect/playback can still read it. Do not claim exactly-once delivery or a
   crash-safe cross-system handoff. The legacy outbox/retry implementation is not
   carried forward merely for completeness; a reliable handoff is a separate scope
   decision if the user wants to study that mechanism later.
2. **Bus fidelity:** Redis Streams substitutes for Kafka's durable central bus; it
   does not reproduce Kafka partitions, replication, or cross-region guarantees.
   Enable Redis persistence for restart demonstrations; an append acknowledgement
   is not automatically a replicated disk guarantee. Pub/Sub remains ephemeral.
3. **Redis replicas ambiguity:** the chapter calls regional Redis nodes read-only,
   while regional aggregators publish to them. Treat them as independently
   writable regional brokers, not Redis replication secondaries. Locally they
   share a server with separate namespaces, an explicitly reduced topology.
4. **Synchronization:** the chapter's server-relative event timeline is assumed.
   No viewer DVR delay, pause-aware posting, video delivery, transcoding, or
   production multi-region clock skew handling is implemented.
5. **Product scale:** batching saves framing, not the underlying 25-billion/s
   worst-case payload fanout. No claim of millions of viewers or production
   readiness is made.
6. **Environment:** preflight found `uv`, `make`, and an installed Python 3.12
   interpreter. The Docker executable was not on PATH at that check. Phase 2
   requires a working Docker engine and Compose plugin for Redis; confirm their
   availability before starting infrastructure. Native Redis is neither required
   nor an allowed fallback, and an in-memory broker must not silently replace it.
   Local network/listening, container pulls, and Python package downloads may also
   need sandbox permission.
7. **Verification at this gate:** only this document and the approved root ignore
   rule have changed. The Phase 2 Makefile/toolchain does not exist yet, so no
   `make check` or new multi-process trace can honestly be reported for Phase 1.
   Validate the staged documentation with `git diff --cached --check`; Phase 2
   must add and pass the prescribed runtime checks before its commit.
