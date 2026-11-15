# Google Docs: watch the backend execute

A learning prototype based on `notes.pdf`: follow one edit through a real WebSocket Server, a message queue, a Collaboration Service that transforms concurrent edits (Operational Transformation), a version history, and back to every editor. **Python 3.13. Redis runs in Docker; the Python services run locally.** No browser frontend.

## Run

Prerequisites: `uv`, `make`, and Docker with Compose running.

```sh
cd design-google-docs
make up-bg
make demo
make exp-conflict_resolution
make exp-snapshot_replay
make exp-offline_sync
make down
```

`make up-bg` starts Redis in Docker and five Python services, and waits for all of them to answer `/health`. `make down` stops them and removes the Redis container. The SQLite file `prototype.db` stays; delete it to start clean.

**Start reading [LEARN.md](LEARN.md).** [DESIGN_MAP.md](DESIGN_MAP.md) has the chapter vocabulary, the step-to-function map, and what was left out on purpose.

## What is real?

| Component | Implementation |
|---|---|
| Document Service | FastAPI on `8000` |
| WebSocket Server x2 | FastAPI WebSockets on `8101`, `8102` |
| Message Queue | Redis Streams `docs:edits:0/1` in, Redis Pub/Sub out (the chapter uses Kafka) |
| Collaboration Service x2 | processes on `8201`, `8202`, one queue each |
| Caching Layer, session records | Redis |
| Metadata, content, version history, snapshots | SQLite tables named as in the chapter (the chapter uses PostgreSQL, MongoDB, Cassandra) |

```mermaid
flowchart TD
    Client[Editor client] -->|edit over WebSocket| WS[WebSocket Server :8101 / :8102]
    WS -->|forward operation| Queue[Redis Stream docs:edits:N]
    Queue --> Collab[Collaboration Service :8201 / :8202]
    Collab -->|transform with OT| Collab
    Collab --> Cache[Redis cache]
    Collab --> History[SQLite version history and snapshots]
    Collab -->|publish committed operation| Topic[Redis Pub/Sub docs:events:ID]
    Topic --> WS
    WS -->|push to every client| Client
    Client -->|create, share, read, history| Docs[Document Service :8000]
    Docs --> History
```

## Commands

| Command | What to watch |
|---|---|
| `make demo-document` | create, share, read; a viewer's edit is rejected |
| `make demo-edit` | the chapter's `BC` example: two users on two servers both end with `ABCD` |
| `make demo-presence` | a cursor update crosses to the other WebSocket Server |
| `make demo-history` | version 7 rebuilt from snapshot 5 plus 2 operations; restore as version 8 |
| `make demo-offline` | edits made offline are rebased over a collaborator's edit, giving `AB!CD` |
| `make exp-conflict_resolution` | naive positions vs OT: how many concurrent pairs converge |
| `make exp-snapshot_replay` | replay from version 0 vs nearest snapshot: operations replayed |
| `make exp-offline_sync` | offline copy replaces the server vs rebased edits: online edits kept |
| `make trace TRACE=...` | merge one trace across every process log |
| `make check` | Ruff, formatting, strict Pyright, and the readability budgets |

## Known issue

`make check` currently **fails on one budget**: the application package is 1011 lines against the skill's `LINE_BUDGET` of 600. Every per-function, per-file, nesting, docstring, naming, and typing check passes. See "Readability budget status" in [DESIGN_MAP.md](DESIGN_MAP.md).

## Limits

This is a happy-path teaching prototype. It has no authentication, retries, de-duplication, failover, or persistence of the offline queue; the full list is in [DESIGN_MAP.md](DESIGN_MAP.md). Content is one plain-text string, not the chapter's tree of blocks and marks.
