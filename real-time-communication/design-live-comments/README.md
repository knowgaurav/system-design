# Live comments: watch the backend execute

A learning prototype based on `notes.pdf`: real network traffic between a comment
API, regional relays, and SSE gateway processes. **Python 3.12 only. Infrastructure
runs in Docker; Python application processes run locally.** No frontend or test suite.

## Run

Prerequisites: `uv`, `make`, and Docker Desktop/Engine with Compose running.
The launcher also finds Docker Desktop on macOS when its CLI is not on `PATH`.

```sh
cd design-live-comments
make up-bg
make demo
make inspect
make inspect-redis
make down
```

`make up-bg` installs locked dependencies, starts Redis in Docker, and waits for
all six Python services to report healthy. `make down` stops this prototype's
process group and Compose services; it **preserves** `prototype.db` and the Redis
volume. Every new start clears old trace logs, not stored comments.

**Start reading [LEARN.md](LEARN.md)** for a command-by-command walkthrough.
[DESIGN_MAP.md](DESIGN_MAP.md) records fidelity choices, ports, and limitations.

## What is real?

| Component | Implementation |
|---|---|
| Comment API / playback | FastAPI process on `8000`; async SQLite history |
| Central event log | Real Redis Stream `comments:ingest` in Docker |
| Regional relays | Independent processes on `8201` / `8202`, both reading every event |
| Regional topics | Real Redis Pub/Sub `comments:us:{stream}` / `comments:eu:{stream}` |
| SSE gateways | Independent processes on `8101`, `8102`, `8103` |
| Regions | Simulated process groups/namespaces, not separate Redis clusters or datacenters |
| Cassandra / Kafka | Substituted by indexed SQLite / Redis Streams |

```mermaid
flowchart TD
    Client[Python client or curl] --> API[Comment API :8000]
    API --> DB[SQLite prototype.db]
    API --> Bus[Redis Stream in Docker]
    Bus --> US[US relay :8201]
    Bus --> EU[EU relay :8202]
    US --> USTopic[Redis US Pub/Sub topics]
    EU --> EUTopic[Redis EU Pub/Sub topics]
    USTopic --> G1[Gateway us-1 :8101]
    USTopic --> G2[Gateway us-2 :8102]
    EUTopic --> G3[Gateway eu-1 :8103]
    G1 --> Viewers[Persistent SSE connections]
    G2 --> Viewers
    G3 --> Viewers
```

## Commands

| Command | What to watch |
|---|---|
| `make demo-post` | SQLite commit, Redis append, `202` response |
| `make demo-fanout` | Six viewers across three gateways; topic sharing and batching |
| `make demo-reconnect` | US → EU reconnect; recover offline comments from storage |
| `make demo-playback` | Time-window pagination, a paused playback clock, and seek |
| `make exp-topic_filtering` | Broadcast vs targeted subscriptions on identical load |
| `make exp-batching` | 0 ms vs 100 ms buffering: frame count vs measured latency |
| `make exp-reconnect` | Live-only reconnect vs `Last-Event-ID` catch-up |
| `make trace TRACE=...` | Merge one real trace across all process logs |
| `make inspect` | Read actual persisted comments, offsets, and trace IDs |
| `make inspect-redis` | Retained Stream entries and currently active Pub/Sub topics |
| `make check` | Ruff lint/format and strict Pyright; no unit-test suite |

Application code is under `src/design_live_comments/`; start with
`comment_service/app.py`, `relay/app.py`, and `gateway/app.py`. Shared wire models,
SQLite queries, and tracing are in `models.py`, `storage.py`, and `tracing.py`.

## Deliberate limits / changes from the first simulation

The old `python3 demo.py` / `server.py` interface is replaced by the Make commands.
The original dependency-free simulation is preserved in Git commit `afe4077`.
Existing `comments.db` and `demo.db` files are not migrated or overwritten.

Each POST creates a new comment. Client-message idempotency, the old outbox worker,
authentication, rate limiting, and production retries are deliberately not included.
A `202` waits for a SQLite commit and Redis append, but **those two writes are not
atomic**. A crash between them can leave a stored comment missing from live fanout;
reconnect/playback can still read it. This is not an exactly-once or production
reliability implementation.

Redis Streams substitute for the chapter's central durable bus, while regional
Pub/Sub remains ephemeral. Relays restart reading from `0-0`; gateways deduplicate
replay overlap, but there are no persisted regional checkpoints. The configured
Redis AOF flush interval is one second, not replicated disk durability. Local
measurements do not establish the chapter's millions-of-viewers capacity target.
