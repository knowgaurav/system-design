# Design Google Drive / Dropbox: prototype design map

## Source and archetypes

Source: [Design Google Drive / Dropbox](design-google-drive.pdf), all 29 PDF pages,
including deep dives 6.1-6.4 and follow-ups 7.1-7.2. The last page ends with quiz
and comment UI. Section numbers below refer to the chapter, not PDF page numbers.

**Media streaming and delivery + real-time communication + distributed
infrastructure:** make resumable, content-addressed block uploads, direct downloads,
delta synchronization, version conflicts, and broker-backed device notifications
visible across real process boundaries.

The chapter has no transcoding or playback pipeline. Its media archetype means
chunked file transfer; do not import video-processing components from other demos.
Redis Pub/Sub supplies notification fanout, not a durable job-processing queue.

Work lives in `media-streaming-and-delivery/design-google-drive/`, with Python package
`design_google_drive`, on branch `sd/design-google-drive`. The user authorized this
new prototype in the existing source-only folder and leaving the three unrelated
Netflix edits untouched. Phase gates remain in force; implementation progress is
recorded at the end of this map.

## Component table

| Component | Chapter section | Fidelity | Implementation | Port(s) |
| --- | --- | --- | --- | --- |
| Desktop devices / local block cache | 4.1, 4.2, 6.2 | real | Async Python clients with deterministic file edits, per-device cached blocks and saved cursor | outbound |
| API Server | 3, 4.1, 4.4 | real | FastAPI entry process; upload sessions, metadata orchestration, download manifests, sync/share forwarding | 8000 |
| Block Server | 4.1, 6.1, 6.4 | real | FastAPI process; SHA-256 verification, existence checks, content-addressed writes, received-chunk tracking | 8100 |
| Cloud Storage / Block Store | 4.1, 5.1 | substitute | HTTP object process backed by separate SQLite BLOB store; objects keyed by SHA-256 | 8200 |
| Sync Service | 4.2, 5.1, 6.3 | real | FastAPI process owning atomic version publication and change-log writes; range reads after a device cursor | 8300 |
| Sharing Service | 4.3, 5.1 | real | FastAPI process; owner verification, share grants, permission checks against committed metadata | 8400 |
| Notification Service x2 | 4.2, 7.1 | real | Separate WebSocket processes, each subscribing to Redis user channels and delivering to its local devices | 8500, 8501 |
| Metadata Database | 5.1, 5.2, 6.3 | real | Dedicated PostgreSQL; real transactions, foreign keys, unique version numbers, row serialization at commit | host 5434; container 5432 |
| Message Queue / message broker | 4.2, 7.1 | real | Dedicated Redis Pub/Sub; one channel per user, fanout to notification replicas | host 6392; container 6379 |
| Load Balancer | 4.4 | skipped | One configured API address; clients explicitly choose a notification replica | none |
| Metadata / permission Redis cache | 4.3, 4.4 | skipped | Direct PostgreSQL reads preserve immediate permission visibility; no cache lesson is required for these flows | none |
| Recipient email | 4.3 | simulated | Trace a recipient notification locally; no email provider or external message | inside sharing |
| Block replication / erasure coding / metadata standbys | 7.2 | skipped | Local stores do not model cloud durability, regional failover, or recovery | none |

Each application service is one OS process with `GET /health`. Notification replicas
have separate Procfile entries and `INSTANCE_ID` values. PostgreSQL and Redis have
native health checks. These ports assume other chapter prototypes are stopped.

PostgreSQL is deliberately real: stale-base detection, concurrent commits, version
uniqueness, and publication with the change log depend on actual transaction
semantics. A SQLite metadata substitute would obscure those races. SQLite is
acceptable behind the separate object-storage HTTP service: only immutable
key-to-bytes access matters there. No cloud durability claim follows from this.

## Vocabulary

Service files below are under `src/design_google_drive/`.

| Chapter term | Code name |
| --- | --- |
| API Server | `api_server/app.py` |
| Block Server | `block_server/app.py` |
| Cloud Storage / Block Store | `cloud_storage/app.py`; `object_store.py`; `objects` |
| Metadata Database | `metadata_store.py`; chapter tables in `schema.sql` |
| Sync Service / change log | `sync_service/app.py`; `change_log` |
| Sharing Service / share record | `sharing_service/app.py`; `sharing`; `ShareRequest`, `ShareRecord` |
| Notification Service / connected devices | `notification_service/app.py`; `connected_devices` |
| Message Queue / user notification channel | `broker.py`; `drive:changes:{user_id}` |
| File / file version / ordered block list | `FileRecord`, `FileVersion`, `BlockReference`; `files`, `file_versions`, `version_blocks` |
| Upload session / instructions / chunk status | `UploadRequest`, `UploadSession`, `UploadInstructions`, `UploadStatus`; `upload_sessions`, `upload_chunks` |
| Complete-upload manifest / committed version | `CompleteUpload`, `CommitResult` |
| Block hash / chunk / stored block | `block_hash`; `UploadChunk`, `StoredBlock`; `blocks` |
| Download response / per-block URLs | `DownloadManifest`; `BlockDownload` |
| Sync cursor / sync response / change | `sync_cursors`; `SyncChanges`, `FileChange` |
| Lightweight push / sync_required | `SyncNotification`; `NotificationType.SYNC_REQUIRED` |
| Base version / conflicting copy / LWW | `base_version`; `ConflictStrategy.COPY`, `ConflictStrategy.LWW` |
| Viewer / editor / owner | `Permission.VIEW`, `Permission.EDIT`; owner from `files.user_id` |
| Device-local cache / saved sync position | `clients/device.py`; `cached_blocks`, `cursor` |
| Permission query / health response / connection readiness | `PermissionCheck`, `HealthStatus`, `ConnectionReady` |
| Trace propagation | unchanged `tracing.py`; `TraceContext`, `TraceEnvelope[SyncNotification]` |

Every structured network payload, including broker/WebSocket messages and health
responses, is a Pydantic v2 model. Byte content travels as a base64 field in the
teaching payloads; metrics count decoded content bytes separately from JSON/HTTP
overhead. This keeps boundary models readable while preserving actual file bytes.

## Flows and step map

Build in chapter order: **A upload -> B download/revision history -> C sync ->
D sharing**. The producer comes before every consumer. Functions below implement
the named steps and their explicit substeps; service functions live in that
service's `app.py`, client functions in
`clients/`. Endpoints call their step functions in order. Thin adapters implement
SQL, object persistence, and broker operations rather than hiding flow decisions.

### A. Upload (4.1 steps 1-6; 6.1 steps 1-4)

1. Client -> API Server: `initialize_upload` persists an upload session and returns
   its `upload_id`, Block Server upload URL, chunk size, and total chunk count.
2. Client: `split_and_hash_file` creates ordered chunks and SHA-256 hashes.
3. Client -> Block Server: `upload_file_chunk` receives one numbered chunk and
   orchestrates A3a, A4, and A5.
   A3a. Block Server: `verify_chunk_checksum` compares the declared SHA-256 with
   decoded chunk bytes.
4. Block Server -> Cloud Storage: `store_content_addressed_block` checks existence
   and writes only an absent hash.
   A4a. Cloud Storage: `check_storage_block` answers a HEAD existence request.
   A4b. Cloud Storage: `put_storage_block` persists the bytes by hash.
5. Block Server -> Metadata DB: `record_received_chunk` records the upload/chunk
   mapping only after storage confirms the object exists.
6. Client -> API Server: `complete_upload` reads the received chunks in numeric
   order and verifies that the entire expected manifest is available.
   A6a. API Server: `verify_upload_manifest` performs those reads and checks before
   forwarding anything to the publication transaction.
7. API Server -> Sync Service: `commit_uploaded_file` forwards the complete manifest.
   A7a. Sync Service: `publish_file_version` atomically creates the file,
   immutable version, ordered block references, reference counts, and change-log
   entries; it returns the committed file/version IDs for confirmation to the client.

Steps 3-5 refine chapter step 3; step 4 is also chapter step 4. Steps 6-7 implement
chapter steps 5-6. The Sync Service owns the publication transaction from the first
flow so later synchronization cannot observe a file without its change record.
The API Server delegates its chapter-described metadata write through this real
HTTP hop. The first gate does not yet require notifications or download consumers.

Resume extension (6.1.3): client -> API Server `read_upload_status` returns received
and missing chunk numbers; client `resume_missing_chunks` sends only the missing
numbers through A3-A5. Interrupt deliberately in the experiment, not the happy demo.
Resending an identical numbered chunk preserves one upload/chunk row. Completing
an upload twice is outside scope; there is no generic idempotency framework.

### B. Download and revision history (3.2; 4.1 steps 1-4; 5.2)

1. Client -> API Server: `read_file_version` reads latest or requested version and
   its block list ordered by `block_order`; no file bytes return through the API.
2. API Server: `generate_block_download_urls` returns a per-block direct storage
   URL, size, checksum, and version identity in the download manifest.
3. Client -> Cloud Storage: `download_file_blocks` fetches independent blocks with
   bounded concurrency.
   B3a. Cloud Storage: `get_storage_block` returns the stored bytes.
4. Client: `reassemble_and_verify_file` concatenates blocks in manifest order and
   checks both block hashes and the complete-file SHA-256.
5. Revision extension: client `restore_file_version` sends the historical version
   number and current `base_version` to `POST /files/{file_id}/restore`.
   B5a. API Server: `prepare_restored_version` reads the server's historical
   references and enters the shared A7 publication hop. This does not create a
   temporary upload session or send the historical bytes through A6.
   B5b. Sync Service: `detect_version_conflict` compares the base with the current
   version while holding the existing file row lock.
   B5c. Sync Service: `record_file_version` updates current metadata and inserts
   an immutable version, then A7a finishes references/counts and the change log.

The demo first downloads v1, produces v2, downloads both explicitly, then restores
v1 as v3. Each version stores its own size and checksum, even after latest changes.
After flow D, `check_file_permission` runs before download URLs are returned.
API download/restore step functions live in `api_server/download/app.py` to keep
each file below 150 lines. The shared A7 function lives in
`api_server/publication/app.py`; `api_server/app.py` retains the upload endpoints
and includes the download router. These are modules of one API Server process.
Client helpers are in `clients/download.py` and `clients/revisions.py`, driven by
`clients/demo_download.py`.

### C. Delta sync, notifications, and offline catch-up (4.2 steps 1-6; 6.2; 7.1)

1. Device B -> Notification Service: `register_device_connection` accepts its
   WebSocket.
   C1a. Notification Service -> Redis: `subscribe_user_changes` subscribes the
   replica to the user's channel.
2. Device A: `detect_changed_blocks` re-chunks an edited file and compares hashes
   with its saved version (chapter sync step 1).
3. Device A -> Block Server: `upload_changed_blocks` sends only new chunks through
   A3-A5; unchanged hashes are references in the complete ordered manifest (step 2).
4. API Server -> Sync Service: reuse `publish_file_version` to commit a new version
   and change positions together (step 3). The transaction's current-version check
   prevents stale updates from silently overwriting newer content.
5. Sync Service -> Redis: `publish_sync_notification` publishes a lightweight
   notification after commit; no file content travels through Redis (step 4).
6. Redis -> each subscribed Notification Service: `consume_sync_notification`
   restores the original trace context.
   C6a. Notification Service -> sockets: `push_sync_notification` delivers the event
   to that replica's local devices (step 4).
7. Device B -> API Server -> Sync Service: `forward_sync_request` routes the call.
   C7a. Sync Service: `read_changes_since_cursor` returns authorized changes in increasing position
   order, a new cursor, and `has_more` (step 5).
8. Sync Service -> Metadata DB: `record_device_cursor` persists the last returned
   position; it is not read from the push notification (step 5).
9. Device B -> Cloud Storage: `download_missing_blocks` fetches only hashes absent
   from its local cache.
   C9a. Device B: `apply_file_changes` reconstructs and verifies the file,
   then saves the returned cursor (step 6).

The demo connects devices to different notification replicas, then proves one edit
crosses Redis and both socket processes. It also disconnects B for two updates,
reconnects, and pulls both changes with B's saved cursor. Pub/Sub never buffers
offline notifications. A connection-ready signal prevents a subscription race in
the demo. Server cursor persistence records delivery; the client's saved cursor
advances only after application, so repeating a pull cannot skip unapplied data.

### D. Sharing (4.3 steps 1-5)

1. Owner -> API Server -> Sharing Service: `forward_share_request` passes the file,
   recipient email, and `view` or `edit` permission.
   D1a. Sharing Service: `create_file_share` orchestrates D2-D4.
2. Sharing Service -> Metadata DB: `verify_file_owner` checks ownership; editors
   cannot re-share under the chapter's explicit owner-only policy.
3. Sharing Service -> Metadata DB: `record_file_share` inserts the recipient grant
   and an initial recipient change-log entry in one transaction.
4. Sharing Service: `notify_share_recipient` logs the simulated email and publishes
   a real sync-required event to the recipient's Redis channel.
5. API Server -> Sharing Service: `check_file_permission` checks committed ownership
   or grants before issuing download manifests or accepting a version publication.

The demo grants view, downloads as the recipient, changes the grant to edit, and
publishes an edit. Recipient change-log entries allow shared content to appear in
sync results. Later file changes produce entries and notifications for the owner
and current recipients. Permission rejection is checked as a focused validation;
it is not expanded into an authentication system. Historical change-log reads
filter against current permissions before returning block URLs.

### Conflict experiment steps (6.3)

1. Two devices edit the same downloaded `base_version` locally.
2. Sync Service `detect_version_conflict` compares base and latest while the file
   row is locked inside the publication transaction. The comparison and commit
   cannot race; disjoint files do not share a global serialization lock.
3. Default `create_conflicting_copy` creates a separately named file/version for
   the second stale upload. The accepted current file and both contents survive.
4. Experiment-only `apply_last_write_wins` publishes the later submitted content
   as the next current version. Controlled increasing edit timestamps match arrival
   order; history remains, but the current file loses the first editor's change.

The common publication entry point selects COPY or LWW through experiment
configuration. Automatic three-way merge is explicitly deferred.

## Data model and access semantics

| Store / table | Keys, indexes, and semantics |
| --- | --- |
| PostgreSQL `users` | `user_id UUID PK`, unique `email`; three seeded users, no account CRUD |
| `files` | Chapter fields: `file_id UUID PK`, `name`, `user_id FK`, `parent_id FK`, `size`, `checksum`, `latest_version`, `is_folder`, timestamps. Indexes `(user_id, parent_id)` and `(user_id, updated_at DESC)`. Seed folders; publish only complete files. |
| `file_versions` | `version_id UUID PK`, `file_id FK`, `version_number`, `size`, `checksum`, `created_at`, `created_by FK`; UNIQUE `(file_id, version_number)`. Per-version checksum extends the chapter for historical verification. |
| `blocks` | `block_hash CHAR(64) PK`, `storage_path`, `size`, `reference_count`, `created_at`. One physical object per hash across demo users. Count distinct retained versions containing the hash, including conflicting copies. |
| `version_blocks` | PK `(version_id, block_order)`, `block_hash FK`; repeated hashes at different positions remain legal. Reconstruct with `ORDER BY block_order`, never hash order. |
| `sharing` | `share_id UUID PK`, `file_id FK`, `owner_id FK`, `shared_with FK`, permission enum, timestamp; UNIQUE `(file_id, shared_with)`; indexes on `file_id` and `shared_with`. |
| `sync_cursors` | `device_id UUID PK`, `user_id FK`, `cursor BIGINT`, `last_sync`; client also persists its applied position locally. |
| `change_log` | Added explicitly because the chapter describes but does not define it: `(user_id, position)` PK, file/version IDs, path, change type, timestamp, trace ID; range index is the primary key. Per-user committed order, not timestamp order. |
| `change_positions` | One row per user; advance while holding its row lock in the file-publication transaction. Multiple recipient rows are locked in user-ID order. Avoid a plain sequence: allocation order need not equal commit order and could cause cursor skips. |
| `upload_sessions` | `upload_id UUID PK`, owner, file ID if updating, `base_version`, metadata, total chunks, chunk size; create session before receiving bytes without publishing a `files` row. |
| `upload_chunks` | PK `(upload_id, chunk_number)`, block hash and size. Upsert the same chunk identity for resume. A completion manifest can reference existing blocks at unchanged positions. |
| SQLite `objects` | `block_hash TEXT PK`, `content BLOB`. Atomic insert-if-absent; GET by hash. Separate object DB, never in the metadata tables. |
| Redis `drive:changes:{user_id}` | `TraceEnvelope[SyncNotification]` containing `sync_required`, changed paths, and notification cursor. Broadcast to both subscribers; no retention, acknowledgments, or competing-consumer semantics. |
| Device cache | `cached_blocks[block_hash] -> bytes`, file -> base version + ordered hash list, and last applied sync cursor; retained across the demo's disconnect/reconnect. |

File publication updates metadata, block references/counts, and each affected user's
log positions in one transaction. Upload/session rows and stored blocks can precede
it, but they cannot make a partial file visible. Reference counts increment once per
distinct block per new version, not on every retransmission or repeated position.
All retained historical versions remain references; no physical deletion is offered.

Cursor text is the decimal form of the internal position, treated opaquely by
clients. Reads use `position > cursor ORDER BY position LIMIT limit + 1` and return
the last included position. No encoding/token framework. The in-memory notification
cursor is a hint; clients fetch using their own last applied cursor.

## Scale-down mapping

| Chapter quantity | Demo quantity | Property preserved |
| --- | --- | --- |
| 500M users, 100M DAU | 3 users; 3 devices for the main owner | Multi-user grants and multiple independently connected devices |
| Up to 10 GB, 4 MiB recommended chunks | 256 KiB default file, 64 KiB chunks | Four independently verifiable, resumable blocks |
| 100 MB edit with 4 MB uploaded, 96% savings | 25 x 4 KiB blocks, one same-size block changed | Exact 1/25 content-byte transfer fraction in the delta experiment |
| 20% uploads / 60% downloads / 20% metadata | Optional 10-operation client schedule: 2 / 6 / 2 | 3:1 download/upload skew; no production QPS assertion |
| 3-5 devices notified per change | 3 sockets spread across 2 notification processes | Broker fanout and per-process socket ownership |
| Seconds to propagate; 30s polling example | Real local hop durations; no injected service speed claims | Push -> fetch -> apply latency measured from one action's trace |
| 30-50% dedup savings | Three files `[Z,X]`, `[X,Y]`, `[Y,Z]` | Six logical blocks become three stored objects: 50% savings |
| 1 / 4 / 16 MB chunk-size tradeoff | CLI-selected 16 / 64 / 256 KiB | Same 1:4:16 granularity ratio for optional user edits |
| Exabytes and regional replicas | One object process, one PostgreSQL instance | Access patterns and atomic visibility only; durability and scale deferred |

Chapter 2.4's `50 billion x 350 bytes = 17.5 TB` is arithmetic-consistent in decimal
units. Its metadata estimate omits growing version/block/change-log overhead; do
not treat the estimate as a package storage budget or a capacity promise.

## Proposed experiments

Each script accepts a CLI flag, uses one fixed seed and identical logical inputs for
both arms, and prints one comparison table. Namespace each arm's file IDs; use
fresh object-store state when physical deduplication would confound the comparison.
Count decoded content bytes and actual traced requests rather than base64 lengths.

1. **`upload_resume` (6.1):** interrupt after two acknowledged chunks; whole-file
   restart vs querying status and sending only missing chunks. Include pre-drop
   requests in both totals; compare attempted content bytes, PUT count, and measured
   completion latency. Verify identical reconstructed checksums.
2. **`delta_chunking` (6.2):** compare full-file transfer, fixed-size delta, and a
   small rolling-fingerprint CDC substitute on the same seeded in-place edit and
   prefix insertion. Match CDC's target mean size to the fixed block size, bound
   minimum/maximum size, and print actual chunk sizes, changed chunks, transferred
   content bytes, and hashing time. Label CDC as educational, not production Rabin.
3. **`conflict_resolution` (6.3):** same two edits from one base, controlled upload
   order and timestamps; LWW vs conflicting copy. Compare edits in the current
   file, separately preserved copies, historical recoverability, file count, and
   commit latency. Do not call LWW irreversible data loss when history retains it.
4. **`deduplication` (6.4):** full-file object identity vs block-hash object identity
   on the same three overlapping files. Compare physical bytes, unique objects,
   and reference counts; verify every file reconstructs. The full-file arm uploads
   each entire file as one content-addressed object through the same storage path;
   the block arm uploads its two chunks. Report request counts alongside savings.

## Assumptions and out of scope

- Section 3.1 uses `/files/upload`, while 6.1 adds `/files/upload/init`; use the
  former for initiation and 6.1's status/chunk/complete suffixes. Returned chunk
  URLs point to the Block Server. Upload bytes follow 4.1's checksum-verifying
  Block Server path; downloads go straight to Cloud Storage.
- Section 3.2 shows a single download URL, while 4.1 describes one URL per block.
  Use a typed ordered block manifest. Local URLs substitute for pre-signed URLs;
  signature verification and expiration are not implemented or claimed.
- Section 6.1 shows Content-MD5, but 4.1 and the schema use SHA-256. Use SHA-256
  for both integrity and content identity; avoid two competing checksum systems.
- Section 6.3 calls scalar `base_version` comparison a version vector. Implement
  its actual scalar example, not a distributed vector-clock protocol.
- Serializing publication on a real file row implements atomic stale-base checking;
  per-user position locks preserve cursor commit order. These locks serve chapter
  transaction requirements, not a general distributed-lock subsystem.
- Cross-user deduplication is a local teaching choice following 6.4's example.
  Account-scoped dedup, convergent encryption, and timing mitigation are discussed
  in the walkthrough rather than claimed as privacy protections.
- Chapter 5.2 says six tables but includes users only by reference and does not
  define the change log or upload sessions. The minimal additions above make the
  described access paths explicit. Folder hierarchy is represented and seeded;
  no general folder CRUD or inherited folder-sharing policy is inferred.
- Revision restoration reuses historical blocks as a new current version. Physical
  deletion, version-retention policy, reference decrements, and garbage collection
  from 6.4 are deferred; keeping all versions cannot justify deleting their blocks.
- Two notification replicas deliberately split one user's sockets, following 7.1's
  fanout diagram. Its separate same-user connection-affinity suggestion is deferred
  so the broker hop remains visible. No consistent-hash router is added.
- Change-log retention is unbounded in this tiny demo: cursors do not expire. The
  full-sync-on-expired-cursor branch, polling fallback, and replica failover are
  deferred. Offline catch-up using a valid saved cursor is included.
- Database commit precedes Pub/Sub publication. There is a crash window between
  them; this is not an exactly-once delivery system. Explicit cursor pulls still
  recover committed changes; no automatic crash-recovery claim is made.
- Immediate permission checks cover new API operations. Already issued direct
  storage URLs and already downloaded bytes are not revoked; demo user IDs are
  caller-supplied identities, without authentication.
- Section 7.2 is fully reviewed but deferred except for upload/download hash
  verification: no replication topology, erasure coding, WAL shipping, PITR,
  corruption repair, or eleven-nines durability simulation.

## Left out on purpose

No login/OAuth, TLS, rate limiting, generic retries, multipart standards tooling,
pagination-token encoding, ORM, distributed lock service, transactional outbox,
notification replay queue, metrics API, general filesystem watcher, desktop UI,
document-format parsing, automatic three-way merge, antivirus scanning, search
engine, CDN, metadata cache, or cloud provisioning. No queue workers, transcoding,
or processing state machine unrelated to this chapter's file-storage mechanism.

## Implementation and verification contract

Scaffold only after approval: Python 3.13 with uv, FastAPI lifespan, httpx,
pydantic-settings, current async PostgreSQL/Redis clients, and aiosqlite for the
object substitute. Check installed library versions before using their APIs.
Use the unchanged tracing template and the Makefile's **user-approved 1,200-line
package budget**; the original Phase 2 gate passed at 581/600 before this approval.
Keep the other readability limits unchanged. Set the checker path to
`../../.agents/skills/sd-prototype-builder/assets/check_readability.py` for this
nested folder. No application scaffold or `make check` target exists in phase 1.

HTTP uses trace headers, Redis uses typed trace envelopes, and WebSocket delivery
includes the originating trace identity. Every DB/object/broker hop is logged with
the existing event vocabulary. Each demo starts `new_trace(sampled=True)` and ends
with `print_trace`; upload-to-device application shares a trace through fanout.
No new trace event or tracing-template modification is planned.

Build and verify one flow per gate. Run `make up-bg`, all available demos,
`make down`, and `make check`; cold-read changed files and commit only this folder.
Keep functions within 25 body lines, files within 150 lines, nesting within two
levels, and the package within 1,200 lines excluding tracing.py. If the selected
scope cannot fit readably, propose a concrete cut at a gate rather than weaken
the checker. Document/SQL size does not excuse oversized Python functions.

## Phase 2 implementation status

Implemented and run: flow A, with API Server, Block Server, Cloud Storage, and the
Sync Service's publication endpoint. PostgreSQL 18 is real infrastructure. The
separate object service uses aiosqlite. Redis, WebSockets, download/revision APIs,
sharing, conflict strategies, and experiments remain planned for later gates.

Installed APIs were checked with `uv pip show` and local signatures: Python
3.13.18, FastAPI 0.165.0, Pydantic 2.14.4, asyncpg 0.32.0, aiosqlite 0.22.1,
httpx 0.28.1, and Uvicorn 0.54.0; exact resolution is in `uv.lock`.

From this folder, run `make up-bg`, `make demo-upload`, `make down`, and
`make check`. The demo sends four chunks in reverse order, repeats chunk 1, checks
the file remains invisible until completion, and verifies committed metadata,
ordered reconstruction, one matching change-log entry, and distinct-version
reference counts. Its repeated first/last block yields four references to three
physical objects. Read-only store assertions live in `clients/verify_upload.py`;
they do not add download endpoints ahead of flow B.

Upload-session request fields are stored as typed JSONB rather than duplicated
columns; `(upload_id, chunk_number)` remains the received-chunk primary key.
Fixed-size manifests are checked for contiguous positions and total decoded size.
The Block Server verifies each SHA-256; whole-file byte verification currently runs
in the demo and will run in the download client, rather than routing file content
through the API Server. The internal publication endpoint trusts the API Server's
checked manifest, without adding a service-auth protocol.

The cloud HEAD response has no body; object PUT acknowledgments use `HealthStatus`.
The Makefile uses `clients/processes.py` to detach Honcho into its own session and
wait for its exit before stopping PostgreSQL. `make down` removes the dedicated
ephemeral PostgreSQL instance; the ignored `objects.db` remains local. Rerunning
the demo safely reuses those immutable objects. No user data outside this folder
is touched.

Cold-read and `make check` pass with **581/600 package lines**. The unchanged
tracing template is excluded from Ruff formatting to preserve the exact supplied
file; strict typing and the readability checker keep their original rules.
At that gate, only 19 package lines remained for the planned flows. The user then
explicitly approved raising `LINE_BUDGET` to 1,200 while retaining 25-line
functions, 150-line files, and two nesting levels. The Phase 3 download commit
applies that approval; no checker rule or global skill file is changed.

## Phase 3 implementation status: download and revision history

Implemented and run: flow B. `GET /files/{file_id}/download?version=N` selects an
immutable version; omitting `version` selects the current version. The API returns
ordered direct-storage URLs. The Python client uses a TaskGroup with concurrency
three, preserves manifest order even if requests finish out of order, and verifies
every block hash/size plus the whole-file SHA-256 and size.

`UploadRequest` now optionally includes `file_id` and `base_version`; omitting them
preserves flow A's new-file behavior. `CompleteUpload` carries the verified file
metadata and ordered block references, separating publication from temporary
upload-session plumbing. SQL locks the current file row, compares the scalar base,
advances its version, and retains historical size/checksum/blocks. All metadata,
reference counts, and change-log writes commit together. Block-reference inserts
take shared block rows in hash order; `block_order` retains reconstruction order.

Stale bases currently receive HTTP 409, propagated through the API. Conflicting
copies and the experiment-only LWW strategy remain planned for the conflict gate;
this interim guard does not claim to implement those resolution strategies.

The demo downloads v1 (262,144 bytes), uploads v2 (139,264 bytes), re-reads v1,
downloads latest=v2, restores v1 as v3, verifies latest=v3, and re-reads v2. Distinct
child traces preserve each action while `print_trace` merges the whole walkthrough.
Read-only assertions check three retained versions, `created/modified/modified`
change-log entries, and reference counts across all retained versions. Trace checks
prove the client fetches four blocks straight from Cloud Storage and the restore
performs zero Block Server or Cloud Storage requests.

Verification: `make up-bg`, `make demo` (upload then download), `make down`, and
`make check`. All pass. The package uses **866/1,200 lines**. Local download URLs
remain unsigned and non-expiring substitutes; no new service or dependency was
needed for this flow. Sync notifications, delta upload, and sharing remain gated.
