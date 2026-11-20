# Google Docs: design map

Source: `notes.pdf` (AlgoMaster "Design Google Docs"), sections 1 to 7.1.

**Archetypes:** real-time communication (collaborative editing), plus asynchronous processing (the message queue between the WebSocket Server and the Collaboration Service).

**Mechanism to make visible:** an edit is applied locally at once, sent over a WebSocket, queued, ordered and transformed by one Collaboration Service per document (Operational Transformation), saved to the version history, and pushed back to every client, so concurrent editors converge.

## Components

| Component | Chapter section | Fidelity | Implementation | Port(s) |
|---|---|---|---|---|
| Clients | 3.1 | real | `clients/editor_client.py`: local echo, pending queue, OT rebase | none |
| WebSocket Server x2 | 3.2 | real | FastAPI WebSocket, `websocket_server/` | 8101, 8102 |
| Message Queue | 3.3 | substitute | Redis Streams `docs:edits:{0,1}` in, Redis Pub/Sub `docs:events:{id}` out (Kafka in the chapter) | 6381 |
| Collaboration Service x2 | 3.4 | real | `collaboration_service/`, one per queue, a document always maps to the same one | 8201, 8202 |
| Caching Layer | 3.5 | real | Redis `docs:cache:{id}` | 6381 |
| Metadata Database | 4.1 | substitute | SQLite `documents`, `document_permissions` (PostgreSQL in the chapter) | file |
| Document Content Store | 4.2 | substitute | SQLite `document_content`, plain text (MongoDB and a JSON tree in the chapter) | file |
| Operation / Version History Store | 4.3 | substitute | SQLite `document_versions`, key `(document_id, version_number)` (Cassandra in the chapter) | file |
| Snapshots | 4.3 | real | SQLite `document_snapshots`, one every 5 operations | file |
| Collaboration session record | 4.4 | real | Redis `docs:session:{document}:{user}` with a 15 s TTL | 6381 |
| Document Service | 5 | real | FastAPI REST, `document_service/` | 8000 |
| CRDT | 6.1 | skipped | the chapter explains why Google Docs uses OT | none |
| Offline storage (IndexedDB, Service Worker) | 7.1 | simulated | the editor client keeps its pending queue in memory while disconnected | none |

## Vocabulary

| Chapter term | Code name |
|---|---|
| WebSocket Server | `websocket_server/` |
| Message Queue | `message_queue.py`, `MessageQueue` |
| Collaboration Service | `collaboration_service/` |
| Caching Layer | `caching_layer.py`, `CachingLayer` |
| Metadata Database, Content Store, Version History Store | `document_store.py`, `DocumentStore` (SQLite tables carry the chapter's table names) |
| Operational Transformation | `operational_transformation.py`, `transform_operation` |
| `document_versions`, `document_snapshots`, `document_permissions` | same table names |
| `clientVersion`, `serverVersion` | `client_version`, `server_version` |
| `permission` (owner, editor, commenter, viewer) | `Permission` |
| `replace_all` operation | `OperationType.REPLACE_ALL` |
| session record (`session: {id}`) | `SessionRecord` |

## Flows and step map

One step is one function. Every function below has a one-line docstring naming its flow and step.

**Edit flow** (chapter 3, "Flow of a Single Edit"). Demo: `make demo-edit`.

| Step | Hop | Function | File |
|---|---|---|---|
| 1. User types a character | user → client | `insert` | `clients/editor_client.py` |
| 2. Client sends the operation over the WebSocket | client → WebSocket Server | `send_next_edit`, `receive_edit_operation` | `editor_client.py`, `websocket_server/app.py` |
| 3. WebSocket Server forwards to the queue | WebSocket Server → Message Queue | `forward_operation_to_message_queue` | `websocket_server/app.py` |
| 4a. Collaboration Service takes the operation | Message Queue → Collaboration Service | `consume_operations_from_message_queue` | `collaboration_service/app.py` |
| 4b. Transform against concurrent operations | Collaboration Service | `transform_operation_against_concurrent_operations` | `collaboration_service/app.py` |
| 4c. Apply to the cached document | Collaboration Service → Caching Layer | `apply_operation_to_cached_document` | `collaboration_service/app.py` |
| 4d. Persist and append to the version history | Collaboration Service → stores | `append_operation_to_version_history` | `collaboration_service/app.py` |
| 5. Broadcast to the WebSocket Servers | Collaboration Service → Pub/Sub → WebSocket Servers → clients | `publish_operation_to_websocket_servers`, `push_operations_to_document_clients` | `collaboration_service/app.py`, `websocket_server/app.py` |
| 6. Clients apply the update | client | `accept_committed_operation` | `clients/editor_client.py` |

**Document flow** (sections 4.1, 5). Demo: `make demo-document`. Functions in `document_service/app.py`: `create_document` (5.1), `check_document_permission` (4.1, in `permissions.py`), `get_document_content` (5.3), `share_document_with_user` (5.5), `get_sharing_settings` (5.6, a `GET`; the chapter's `POST` is a typo that its own comments point out).

**Live cursor flow** (section 4.4). Demo: `make demo-presence`. `receive_cursor_update` → `broadcast_cursor_to_document_clients`, both in `websocket_server/cursors.py`.

**Version history flow** (section 6.2). Demo: `make demo-history`. `list_document_versions` → `find_nearest_snapshot` → `replay_operations_from_snapshot` → `restore_version`, all in `document_service/version_history.py`. A restore queues a `replace_all` operation, so it travels the edit flow from step 3 and becomes a new version.

**Offline sync flow** (section 7.1). Demo: `make demo-offline`. Client side only: `insert` while disconnected queues the edit (`PendingEdits.add`), then `connect` → `pull_missed_operations` → `PendingEdits.rebase_over` → `send_next_edit`.

## Data model

| Store | Key | Notes |
|---|---|---|
| `documents` | `document_id` | title, owner |
| `document_permissions` | `(document_id, user_id)` | `permission` enum |
| `document_content` | `document_id` | `content` text, `current_version` |
| `document_versions` | `(document_id, version_number)` | one JSON operation per row, append-only; the chapter's partition key and clustering key |
| `document_snapshots` | `(document_id, version_number)` | full content, one every 5 versions, plus version 0 |
| `docs:edits:{0,1}` | Redis Stream | one per Collaboration Service; `crc32(document_id) % 2` picks it |
| `docs:events:{document_id}` | Redis Pub/Sub | committed operations and cursors |
| `docs:cache:{document_id}` | Redis string | `DocumentState` JSON |
| `docs:session:{document}:{user}` | Redis string with TTL | `SessionRecord` JSON |

## Scale-down mapping

| Chapter | Demo |
|---|---|
| ~167K operations/sec, 100K active sessions | a handful of operations per demo; no load test |
| Kafka partitions keep one document on one Collaboration Service | 2 Redis Streams, `crc32(document_id) % 2` |
| Snapshot every 100 operations or 5 minutes | every 5 operations |
| Session TTL 1 to 5 minutes | 15 seconds |
| 2B documents, 300 TB | one SQLite file |

## Experiments

| Name | Tradeoff (chapter section) | Before | After |
|---|---|---|---|
| `make exp-conflict_resolution` | naive positions vs OT (6.1) | operations applied as written | operations transformed |
| `make exp-snapshot_replay` | replay from version 0 vs nearest snapshot (4.3, 6.2) | `use_snapshots=false` | `use_snapshots=true` |
| `make exp-offline_sync` | offline copy replaces server vs rebased offline edits (7.1) | offline copy computed locally | real reconnect, pull, and rebase |

Each uses seed 7 and the same load on both sides.

## Assumptions and out of scope

- The chapter models content as a tree of blocks and marks. This prototype keeps one plain-text string, so OT sees single-character inserts and deletes, as in the chapter's own `BC` example.
- Offline: the chapter stores the queue in IndexedDB. Here it stays in memory while the client is disconnected, so closing the client loses it.
- The chapter does not say how the WebSocket Server learns the user. The demos send `x-user-id` and a `user_id` query parameter, which is a stand-in, not authentication.
- Chapter capacity numbers mix users and sessions; none of them is reproduced.
- Cold snapshot archive in S3 or GCS (4.3) and Differential Synchronization (6.1) are not built.

## Left out on purpose

A production system would need these. The chapter does not teach them, so they are not built.

- Operation-ID de-duplication and idempotent commits.
- Locks or compare-and-swap around the commit; one Collaboration Service per document makes this unnecessary here.
- Re-checking permission on every edit and when permissions change (the permission is read once, when the WebSocket opens).
- Validating the cache against the database before use.
- Stream acknowledgement, pending-entry recovery, and worker failover. The Collaboration Service starts reading at the end of its queue.
- Detecting gaps or overlaps in Pub/Sub delivery.
- Persisting the offline queue across a client restart.
- Rich text: formatting marks, blocks, tables, and images.
- Soft delete of documents (`DELETE /documents/{id}`, 5.4) and the `commenter` role having any extra effect.
- Process-identity checks, port pre-flight, and rollback in startup; the template Makefile covers startup and shutdown.
- Authentication, TLS, and rate limiting.

## Readability budget status

`make check` runs the readability budgets. Function length, file length, nesting, docstrings, naming, and typing workarounds pass. **The package total fails: 1011 lines against `LINE_BUDGET` 600.** I did not raise the budget. The package carries five flows; the lines are split roughly as follows.

| Part | Lines |
|---|---|
| Edit flow (WebSocket Server, Collaboration Service, OT, Message Queue) | about 400 |
| Document and version history flows (Document Service, Document Store) | about 340 |
| Models, wiring, settings, Caching Layer, cursor flow | about 275 |

The edit flow alone is about 400 lines, and the version history and cursor flows are only about 145 lines of flow code (`version_history.py` 107, `cursors.py` 36) plus their share of the models and store. Cutting whole flows therefore cannot reach 600. Meeting the budget needs a decision from you: drop several flows, or accept a larger budget.
