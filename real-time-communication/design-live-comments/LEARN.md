# Live comments — run this, watch this

The point is to follow **one comment**, not to memorize a framework. Start with
`notes.pdf` beside this file. The design is split into the same write, live-read,
and historical-read paths, with real network boundaries.

## 1. Bring up the topology

**Chapter:** High-Level Design; Database and Messaging Layer Design.

```sh
cd design-live-comments
make up-bg
```

Watch for **all six services healthy**. Redis is a Docker container; the comment
API, two regional relays, and three SSE gateways are independent local processes.
`Procfile` lists each process and its `INSTANCE_ID`. Ports are in `DESIGN_MAP.md`.
Python is pinned to 3.12 in `.python-version` and `pyproject.toml`.

For live service traces, open `logs/honcho.out` in the editor. Each process also
writes structured `logs/<service>_<instance>.jsonl`; the merged trace at the end
of each demo is easier to follow than interleaved concurrent output.

## 2. Post a comment and inspect the data

**Chapter:** Write API; Posting a Comment; Database Design.

```sh
make demo-post
make inspect
make inspect-redis
```

Look for `CALL → RECV → WRITE → PUBLISH → SEND`, then the regional relay events.
The API commits one comment row before appending its traced envelope to
`comments:ingest`. `202` means that handoff completed, not that viewers acknowledged
anything. With no viewer subscribed, regional Pub/Sub keeps no delivery history.

`make inspect` opens the actual SQLite file read-only. You can also inspect it
using the SQLite CLI, if installed:

```sh
sqlite3 -header -column prototype.db 'SELECT stream_id, started_at_ns FROM streams;'
sqlite3 -header -column prototype.db 'SELECT stream_id, comment_id, offset_ms, trace_id FROM comments ORDER BY created_at_ns LIMIT 10;'
sqlite3 prototype.db '.schema comments'
```

There is **one durable comment row**, not one per viewer. Its primary key is
`(stream_id, created_at_ns, comment_id)`: the stream groups history and server
time orders it, with a unique tie-breaker. `offset_ms` is relative to the stream's
first comment/start. The `envelope` JSON includes the original user/text and trace
context, so later replay still identifies where the comment originated.

Redis has a separate retained Stream entry, carrying that envelope. A regional
Pub/Sub topic is not another persistent table. `make inspect-redis` shows the
Stream length, active channels, and first retained event without requiring a
host-installed Redis CLI.

## 3. Watch one comment reach multiple gateways

**Chapter:** Read API; Receiving a Comment; Topic-Based Subscription; Tiered Fanout.

```sh
make demo-fanout
```

Look for six viewers each receiving three comments. The demo opens two viewers on
each gateway, plus an unrelated-stream viewer on the EU gateway. US-1 and US-2
each report **two viewers but one upstream topic subscription**. EU reports three
viewers and two topics because it serves two streams.

A real trace from a verified run included:

```text
17:03:49.869  comments#1        RECV       e973275f  POST /v1/streams/fanout-13b4e347/comments +1.2ms
17:03:49.871  comments#1        WRITE      e973275f  comments stream=fanout-13b4e347      +3.0ms
17:03:49.872  comments#1        PUBLISH    e973275f  comments:ingest                      +4.0ms
17:03:49.872  relay#us          CONSUME    e973275f  comments:ingest region=us            +4.0ms
17:03:49.873  relay#us          PUBLISH    e973275f  comments:us:fanout-13b4e347          +4.8ms
17:03:49.873  gateway#us-1      CONSUME    e973275f  regional stream=fanout-13b4e347      +4.8ms
17:03:49.974  gateway#us-1      DELIVER    e973275f  SSE comment                          +106.1ms
17:03:49.975  client#fanout     CONSUME    e973275f  client received SSE                  +107.3ms
```

Your IDs and timings will differ. Both relays consume the original event; each
republishes locally. A gateway consumes once per stream and copies into local
viewer buffers. It does not own a copy of the database.

Every SSE comment batch contains `TraceEnvelope[Comment]` objects; each comment
keeps its own trace even when several share a network frame. The SSE `id` is an
opaque cursor for the last comment in that batch, not the Redis Stream entry ID.

## 4. Quantify topic filtering and batching

**Chapter:** Fanout Optimization; Message Batching and Coalescing.

```sh
make exp-topic_filtering
make exp-batching
```

These start temporary gateway processes on **8111 and 8112**, send the same seeded
input to both sides, print one table, and stop the temporary processes. The main
services must already be up. No restart or configuration mutation of your normal
gateways is needed.

In one verified run, topic filtering consumed **24 messages with broadcast versus
12 with targeted subscriptions**, while delivering the same 12 comments. The other
12 messages belonged to a different stream and were dropped by the broadcast side.

Batching used **12 SSE frames without buffering versus one frame with a 100 ms
window**. Measured median latency was 4.5 ms versus 71.0 ms in that run. This is the
tradeoff: fewer frames, more waiting. Batching does **not** reduce the bytes of
comment content that each viewer needs to receive.

These are tiny mechanism comparisons, not load/capacity benchmarks. The same
seed and offered input are used on both sides; OS scheduling still changes latency.

## 5. Disconnect and recover through another region

**Chapter:** Read API (`Last-Event-ID`); persistent history.

```sh
make demo-reconnect
make exp-reconnect
```

The demo receives an initial comment on a US gateway, disconnects, posts three
comments, then reconnects through EU with the saved cursor. All three offline
comments arrive from SQLite history, followed by normal live delivery.

Follow the reconnect trace: `gateway CALL → comments READ → gateway SSE delivery`.
Replay delivery carries the original comment trace; the history HTTP request has
the new reconnect trace. Both are visible in the JSON logs.

The gateway subscribes **before** requesting a high-water mark from the API. New
live events are buffered while history is paged through that mark. Duplicate IDs
from the overlapping replay/live paths are suppressed. There is no per-viewer
persistent inbox and no assumption that Pub/Sub remembers disconnected clients.

The comparison deliberately misses five offline comments with live-only reconnect
and recovers all five with `Last-Event-ID`; the verified run had zero duplicates.
This is an explicit client reconnect, not a production retry framework.

## 6. Replay a recording's timeline

**Chapter:** Stream Playback.

```sh
make demo-playback
```

Watch two comments in the first page and one in the second. Each page belongs to
one half-open time window `[start_time, start_time + duration)`, relative to stream
start. A cursor pages within that window; it must not be reused for another stream
or time window. `next_start_time` becomes available only when the window is complete.

The Python player runs an accelerated clock, pauses without advancing its position,
then seeks to the final comment's offset. Seeking requests a new window rather
than downloading all history or keeping a server-side video-player session.

## 7. Drive it yourself with curl

Keep the services up. Open a viewer in another terminal:

```sh
curl -N http://127.0.0.1:8101/v1/streams/my-match/comments/subscribe
```

Wait for the `ready` event, then post:

```sh
curl -i -X POST http://127.0.0.1:8000/v1/streams/my-match/comments \
  -H 'Content-Type: application/json' \
  -d '{"user_id":"u1","username":"Alice","text":"GOAL!"}'
```

The stream is created on its first POST. Repeating a POST creates another comment;
there is no client-message idempotency layer in this prototype.

```sh
curl 'http://127.0.0.1:8000/v1/streams/my-match/comments?start_time=0&duration=180&limit=2'
curl http://127.0.0.1:8101/stats
curl -N -H 'Last-Event-ID: 0' http://127.0.0.1:8103/v1/streams/my-match/comments/subscribe
```

Zero explicitly replays all history; normally reuse the **opaque `id` string** from
a received SSE event. With no cursor a new connection is live-only. An old stream
retains its original start time across restarts, so choose playback windows using
the returned `offset_ms` rather than assuming every new comment is near offset zero.

To inspect one trace, replace the ID below with one printed by your run:

```sh
make trace TRACE=e973275f
```

## 8. Stop and check

```sh
make check
make down
```

Ruff and strict Pyright check all prototype Python source, clients, experiments,
and scripts. There is no unit-test suite. Shutdown stops the prototype's application
process group and Docker services; SQLite data and the named Redis volume remain.
Trace logs remain available until the next `make up-bg` clears them.

## Where the simplifications matter

- SQLite substitutes the chapter's wide-column history access pattern; it does
  not demonstrate distributed database throughput or hot-partition handling.
- The two regions share one Docker Redis instance with different namespaces.
  Physical region isolation, geo-DNS, and real cross-region replication are not shown.
- Redis Streams substitute for the central durable bus. Every relay starts at
  `0-0`; there are no persisted regional checkpoints. Restart can republish old
  events. Gateway/client IDs support dedup; this is not exactly-once delivery.
- SQLite commit and Redis append are **not atomic**. A crash between them leaves
  stored history that may not have reached the live path. The old simulation's
  outbox/retry machinery was removed to focus on the chapter's network mechanics.
- Redis AOF uses `appendfsync everysec`; it is not replicated disk durability.
- Queues are bounded, but this is not a hardened production SSE server. Authentication,
  TLS, rate limits, moderation, archival, and media playback are intentionally absent.

## Things to try

1. After `make down`, run `BATCH_WINDOW_MS=0 make up-bg`, then `make demo-fanout`.
   Watch frames increase and buffering latency disappear. Stop again afterward.
2. Change `VIEWER_QUEUE_SIZE` to a tiny value, generate a burst, and inspect `DROP`
   logs plus the `reconnect` control event when a viewer cannot keep up.
3. Keep two curl viewers on the same gateway/stream. Close one, inspect `/stats`,
   then close the other. Only the last disconnect removes the topic subscription.
4. Set `RELAY_DELAY_MS=75` when starting the stack. Follow the same trace and find
   which hop gained latency. This injects delay into both regional relays, not a
   claim about actual geographic distance.
5. Change the two relays into one shared consumer group and predict the failure:
   regions would divide events instead of both receiving them.
6. Try a pagination token against another stream or another playback window;
   the API should reject it instead of skipping or duplicating comments.
