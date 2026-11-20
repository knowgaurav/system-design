# Google Docs: run this, watch this

Keep `notes.pdf` open beside this. Each step names the command, what to look for, and the chapter section it shows.

## 1. Bring everything up

**Chapter:** 3 (high-level architecture).

```sh
cd design-google-docs
make up-bg
```

Expect `All services healthy`. Open `logs/honcho.out` to see raw service output.

| Process | Port | Job |
|---|---|---|
| `documents` | 8000 | REST API: create, share, read, version history |
| `websocket_server_1`, `_2` | 8101, 8102 | WebSocket connections for editors |
| `collaboration_service_1`, `_2` | 8201, 8202 | transform, save, and broadcast edits |

## 2. Create, share, and read a document

**Chapter:** 4.1 (permissions), 5 (APIs).

```sh
make demo-document
```

Look for `bob reads 'Draft' as viewer`, then `bob's edit rejected: viewer cannot edit`. In the trace, find `READ document_permissions (user=bob)` and the `REJECT` line from `websocket_server`. Start in `document_service/app.py`, at `create_document`.

## 3. Follow one edit across two users

**Chapter:** 3 ("Flow of a Single Edit"), 6.1 (OT).

```sh
make demo-edit
```

Sam inserts `A` at 0 and Aditi inserts `D` at 2 into `BC`, at the same moment, on different WebSocket Servers. Look for `sam sees 'ABCD', aditi sees 'ABCD'`.

Read the trace top to bottom. One edit shows these hops, in order:

```text
STATE    local echo insert              the client shows the edit at once (step 1)
SEND     client sends insert            over the WebSocket (step 2)
RECV     WebSocket edit                 websocket_server
ENQUEUE  docs:edits:N                   websocket_server -> message queue (step 3)
DEQUEUE  docs:edits:N                   collaboration_service (step 4a)
STATE    OT transformed against N       how many concurrent operations it was rewritten over (4b)
WRITE    docs:cache:...                 the cached document (4c)
WRITE    document_versions (version=N)  the version history (4d)
PUBLISH  docs:events:...                broadcast (step 5)
DELIVER  edit_broadcast -> user         websocket_server pushes to each client
```

Find the edit whose `OT transformed against 1 concurrent operations`: that is the one the Collaboration Service had to rewrite. Open `collaboration_service/app.py`; its docstring lists the steps and `consume_operations_from_message_queue` calls them in order. Then read `operational_transformation.py`.

## 4. Live cursors

**Chapter:** 4.4.

```sh
make demo-presence
```

Look for `WRITE docs:session:<document>:alice` with `ttl_seconds=15`, then `bob sees alice's cursor at 2`. The cursor reaches Bob through the other WebSocket Server because both are subscribed to the same Redis topic. Read `websocket_server/cursors.py`.

## 5. Version history and restore

**Chapter:** 4.3, 6.2.

```sh
make demo-history
```

Look for `version 7 = '1234567': snapshot 5 + 2 replayed`: the Document Service started from the newest snapshot at or before version 7 and replayed only two operations. Then `restore of version 2 became version 8: '12'`: a restore is a new `replace_all` edit, so the history keeps growing and nothing is rewritten. Read `document_service/version_history.py`.

## 6. Offline sync

**Chapter:** 7.1.

```sh
make demo-offline
```

Alice disconnects and types `A` and `D` into `BC` (`alice offline sees 'ABCD', 2 edits queued`). Meanwhile Bob inserts `!`. When Alice reconnects, the client pulls Bob's operation, transforms its queue over it, and sends it. Expect `after reconnect alice sees 'AB!CD', bob sees 'AB!CD'`. Read `clients/editor_client.py` and `clients/pending_edits.py`.

## 7. Compare the tradeoffs

**Chapter:** 6.1, 4.3, 7.1.

```sh
make exp-conflict_resolution
make exp-snapshot_replay
make exp-offline_sync
```

Each prints one table with the same seed on both sides. Look for: how many concurrent pairs converge without and with OT; operations replayed from version 0 vs from a snapshot (latency may barely change on a tiny local log, so compare the operation counts); and how many online edits survive an offline overwrite vs a rebase.

## 8. Trace any request, then stop

```sh
make trace TRACE=<an id printed by a demo>
make check
make down
```

`make check` currently reports one failure, the package line budget; see `DESIGN_MAP.md`.

## Things to try

1. In `clients/demo_edit.py`, change Aditi's insert to position 0 so both users insert at the same place, and drop the `ABCD` assertion. Both clients should still agree (the run I tried ended with `DABC` on both). Which user's character goes first, and why?
2. In `operational_transformation.py`, make `shift_past_earlier_insert` return `operation` unchanged. Rerun `make exp-conflict_resolution` and `make demo-offline`.
3. Set `SNAPSHOT_EVERY_OPERATIONS=10` before `make up-bg` and rerun `make exp-snapshot_replay`. How many operations does the snapshot side replay now?
4. Kill `collaboration_service_1` (`kill` its pid shown in `logs/honcho.out`) and edit a document that maps to it. Where does the edit wait, and what does a restart do with it?
5. Wait 20 seconds after `make demo-presence` and look for the session key in Redis with `docker compose exec redis redis-cli keys 'docs:session:*'`. Why is it gone?
