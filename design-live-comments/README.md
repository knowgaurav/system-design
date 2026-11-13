# Live comments: implementation playground

A small, **Python 3.9+ / standard-library-only** companion to `notes.pdf`.
No frontend, containers, dependencies, or test suite. The goal is to see **where data
lives and how it moves**, not to build production infrastructure.

**SQLite is real persistent storage. Brokers, regions, and gateways are simulated
inside one process.** An optional HTTP server exposes real POST, playback, and SSE
endpoints so you can experiment with `curl`.

## 1. Start with the narrated demo

From this repository's root:

```sh
cd design-live-comments
python3 demo.py
```

It walks through:

1. Multiple viewers sharing a gateway's stream subscription.
2. A comment being stored **before** it is distributed.
3. A burst of comments being batched into one SSE event.
4. A disconnected viewer catching up from storage with `Last-Event-ID`.
5. An unavailable region, outbox retry, and duplicate suppression.
6. A slow viewer overflowing its queue without blocking other viewers.
7. Time-windowed playback with cursor pagination, plus the actual database rows.

By default the database is in memory. To preserve it for inspection:

```sh
python3 demo.py --db demo.db
sqlite3 -header -column demo.db 'SELECT * FROM streams;'
sqlite3 -header -column demo.db 'SELECT comment_id, stream_id, comment_text, offset_ms FROM comments;'
sqlite3 -header -column demo.db 'SELECT * FROM outbox;'
```

Use a **new file name** for another persisted demo run; it deliberately refuses to
overwrite existing data. `server.py`, in contrast, reopens its existing database.

## 2. Read the code in this order

| File | What it demonstrates | Production counterpart |
|---|---|---|
| `models.py` | The comment carried through every layer | Event / API schema |
| `storage.py` | Indexed comment log, stream start time, atomic comment + outbox insert | Database and reliable publish handoff |
| `broker.py` | Central bus → regional relays → per-stream topics | Kafka / managed Pub/Sub → regional Redis Pub/Sub |
| `gateway.py` | First/last viewer subscriptions, viewer queues, batching, dedup, reconnect replay | Stateful SSE gateway fleet |
| `comment_service.py` | Validation, ingestion, outbox dispatcher, playback query; wires the playground together | Comment service and background workers |
| `demo.py` | Explicitly advances delivery to make the flow visible | A narrated experiment |
| `server.py` | Thin HTTP/SSE adapter over the same logic | Load balancer + HTTP and SSE servers |

The demo explicitly calls `app.worker.flush()`. The HTTP server runs that same
worker every 50 ms. **A `202` response does not wait for viewer delivery.**

## 3. Follow one comment

```mermaid
flowchart TD
    P[POST a comment] --> T[SQLite transaction]
    T --> C[Insert comment]
    T --> O[Insert pending outbox row]
    T --> A[Commit then return 202]
    O --> W[Outbox worker publishes]
    W --> B[Central broker]
    B --> U[US regional relay and broker]
    B --> E[EU regional relay and broker]
    U --> U1[Gateway US-1]
    U --> U2[Gateway US-2]
    E --> E1[Gateway EU-1]
    U1 --> V[Per-viewer queues]
    U2 --> V
    E1 --> V
    V --> S[Batch up to 20 comments over 100 ms]
    S --> SSE[SSE event with last comment ID]
```

**Storage:** one comment row, not one copy per recipient. `outbox` has a corresponding
publication record. The comment ID is SQLite's increasing integer; IDs are global
and may have gaps within an individual stream. Server timestamps determine
`offset_ms = created_at_ms - stream.started_at_ms` for playback. Client clocks do
not control ordering. A backwards server-clock step is clamped in this example.

**Distribution:** the worker publishes to `all-comments`. Each regional relay
republishes to `comments:{stream_id}` on its own broker. A gateway subscribes when
its first viewer joins a stream and unsubscribes when its last viewer leaves.
Two viewers on US-1 therefore share one upstream subscription; a viewer on US-2
needs a second one. Each gateway copies incoming comments into its viewers' bounded
queues. No comments are durably stored in the gateway.

**Delivery:** a single-comment SSE event is named `new_comment`; a batch is named
`comments` and contains `{"comments": [...]}`. Its `id` is the last comment ID in
the batch. Heartbeat comments keep otherwise-idle HTTP connections active. A queue
overflow produces a `reconnect` control event and closes the connection; reconnect
using the last successfully received event ID. A production client should also dedup
by comment ID, since a connection can fail at any point during delivery.

**Reconnect:** subscribe to the broker **before** taking a database high-water mark.
Replay persisted comments after the client's cursor through that mark in small
pages, then drain the buffered live events. Skip IDs already sent. This closes the
usual replay/subscribe race without loading all history into memory. With no cursor,
a new subscription starts live-only; `after=0` explicitly requests all history.

## 4. Try the real HTTP endpoints

Start this in one terminal; it creates/reuses `comments.db` and seeds `match-1` and
`concert-1`:

```sh
python3 server.py
```

In a second terminal, subscribe and wait for `: connected`:

```sh
curl -N 'http://127.0.0.1:8080/v1/streams/match-1/comments/subscribe?gateway=us-1'
```

Optionally subscribe from another terminal using `gateway=eu-1` or `gateway=us-2`.
Then post a comment:

```sh
curl -i -X POST http://127.0.0.1:8080/v1/streams/match-1/comments \
  -H 'Content-Type: application/json' \
  -d '{"user_id":"u1","username":"Alice","text":"GOAL!","client_message_id":"phone-1"}'
```

The POST returns `202`; the subscribers receive the same comment. Repeat the POST
with the same `client_message_id`: you get the original comment with `created: false`,
not another row or another publish. Use a new ID for another comment. Reusing an ID
with different text is rejected.

Read playback and internal state:

```sh
curl 'http://127.0.0.1:8080/v1/streams/match-1/comments?start_time=0&duration=180&limit=2'
curl http://127.0.0.1:8080/debug/state
```

Playback windows are **[start_time, start_time + duration)**, in seconds relative
to the stream's start. All results include `offset_ms`. If `next_pagination_token`
is non-null, pass it as `pagination_token` with the **same time window**. Advance
to `next_start_time` only after the current window has no further pages. Seeking
means making a request with a different `start_time`; no server-side player state
is needed. For this playground, cursor tokens are plain comment IDs, scoped by
convention to the stream/window, not signed opaque tokens.

Reconnect using an ID from a previously received event (zero replays everything):

```sh
curl -N -H 'Last-Event-ID: 0' \
  'http://127.0.0.1:8080/v1/streams/match-1/comments/subscribe?gateway=eu-1'
```

Stop/restart the server, then reconnect again: the database still supplies history.
Published rows are not automatically broadcast again merely because a server
restarted. Pending outbox rows **are** retried.

## 5. Reliability: what the example does and does not promise

The notes suggest persisting and publishing asynchronously in parallel. If the
service returns `202` before either operation is durable, a crash can lose an
accepted comment. Here, the comment and outbox row **commit together first**.

- Crash before commit: nothing accepted; the caller can retry.
- Crash after commit, before publish: pending outbox row survives.
- Crash after publish, before marking it published: retry can publish twice.
  Stable IDs allow gateway/client dedup. This is **not exactly-once delivery**.
- No connected viewers: the live publish disappears; durable history remains.
- Viewer disconnect: replay uses the comment table, not Pub/Sub history.
- Slow viewer: disconnect and replay rather than grow memory without bounds.

There is one dispatcher, so publication follows committed IDs. The simulated
regional callbacks run synchronously: a failed EU publish leaves the row pending
and a retry may also repeat delivery to the US. This makes failure behavior easy to
see; real independent regional consumer groups isolate regional lag.

This is **single-machine durability**, not replicated or disaster-proof storage.
Gateway queues, broker subscriptions, and regional state disappear on restart.

## 6. How the same design becomes real infrastructure

Keep the boundaries; replace the implementations, not the entire application:

- **Ingestion:** stateless HTTP service behind a load balancer. Authenticate JWTs
  and derive `user_id`/`username` from trusted identity, validate size, apply
  Redis-backed rate limits. This playground trusts its JSON body and does none of
  that. Stream IDs here are readable labels instead of the PDF's UUIDs.
- **Durable handoff:** this SQL/outbox approach works with a transactional database.
  Alternatively, acknowledge a replicated durable ingest log before returning
  `202`, and have independent consumers persist history and distribute events.
  Do not assume a Cassandra write and a broker publish form one atomic transaction.
- **History:** Cassandra/Scylla or DynamoDB with time-bucketed, optionally sharded
  stream partitions, and time/ID clustering. One unbounded `stream_id` partition
  will become hot/huge. Merge shard results for chronological playback. Use
  distributed time-sortable IDs rather than copying SQLite's global counter.
- **Fanout:** Kafka / managed Pub/Sub as the central durable bus. **Each region needs
  its own consumer group/subscription** so every region gets every relevant event.
  Regional aggregators republish into regional Redis topics; local gateways
  subscribe only for active streams. Redis Pub/Sub itself does not retain history.
- **Gateways:** async SSE servers with connection limits, bounded buffers, graceful
  drain, and heartbeats. Disable proxy response buffering and use suitable idle
  timeouts; route viewers to nearby regions. Scale on active connections, egress,
  and queue pressure, not just HTTP requests/second.
- **Playback/cold storage:** keep recent indexed data hot; archive older time chunks
  to object storage with a time-range index. This example queries SQLite for all
  history; it does not implement archival or a video player.
- **Observe:** acceptance-to-delivery latency, oldest pending outbox age, regional
  consumer lag, active connections, slow-consumer disconnects, and publish retries.

The PDF's worst case is **25 billion comment deliveries/second**. At 150 bytes per
comment, that's roughly **3.75 TB/s of payload**, before protocol overhead. Batching
reduces framing, not those payload bytes. A real product must budget that fanout or
introduce sampling/top-comments/audience segmentation; this playground does not
claim to reach that scale or prove the <500 ms latency target.

The optional HTTP wrapper binds to **127.0.0.1 only** and uses one thread per SSE
connection. `/debug/state` exposes all data. It is intentionally for local learning,
not deployment. Moderation, reactions, replies, frontend rendering, real
multi-region networking, and production authentication are outside this example.
