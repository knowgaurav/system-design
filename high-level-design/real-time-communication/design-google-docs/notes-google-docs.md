---
title: Google Docs
tags: [hld, case-study, real-time, collaboration, operational-transform, crdt]
difficulty: hard
last_revised:
---

# Google Docs

![[diagram-google-docs.excalidraw]]

> [!summary] 30-second answer
> Every editor changes a local copy at once and sends small operations, not the whole text. One server owns each open document, puts operations in order, shifts positions so they still make sense (operational transform), appends them to a log and broadcasts them. Everyone applies the same ordered list, so every copy ends up the same. Snapshots keep loading fast.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Create, share, edit together, cursors, offline edits, version history | Comments, import/export, spell check | ~100 ms to others, same final text for all, no lost edits |

## Numbers

| What | Working | Result |
|---|---|---|
| Users | 100M a month | ~50M a day, ~1M at once |
| Edits | 100K typing × 100 keys/min ÷ 60 | ~167K/s |
| Current text | 2B docs × 100 KB | 200 TB |
| History | 2B × 50 changes × 1 KB | 100 TB |

Clients should group keystrokes for ~50 ms, which cuts that edit rate several times.

## API and data

- **HTTP:** create, open, share, list versions
- **WebSocket:** `edit` (operation + base version), `ack` (new version), `remote`, `cursor`

| Store | Holds |
|---|---|
| PostgreSQL | Owner, title, permissions |
| Cassandra | Operation log: partition `doc_id`, sorted by version, append only |
| Object store | Snapshots of the full text |
| Redis | Cursors and who is online, with expiry |

## Life of one edit

1. Ana types. Her screen changes immediately.
2. Client sends `insert "S" at 3, based on v7`.
3. The gateway routes by `doc_id` to the server that owns the document.
4. Server shifts it past anything newer than v7, gives it the next version, appends it to the log.
5. Ana gets an ack. Ben gets the shifted operation.

A client keeps **one unacknowledged batch in flight** and queues the rest. That keeps the shifting simple.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Operations | Send the whole document | Tiny messages, and two edits can be combined |
| OT with a server | CRDT | We have a server anyway. Text stays compact |
| One owner per document | Any server | A single order without cross-server locks |
| Log + snapshots | Overwrite in place | History, undo and recovery from the same data |
| Show locally first | Wait for ack | Typing can't lag |

## Deep dive 1: OT or CRDT?

| | Operational transform | CRDT |
|---|---|---|
| Idea | Shift positions based on what came first | Every character has a permanent ID, so order never matters |
| Needs a central order | Yes | No |
| Data size | Small | Larger: IDs, and markers for deleted text |
| Hard part | Correct rules for every pair of operations | Memory use and cleaning up |
| Best for | Server-based editors | Offline-first or peer-to-peer |

**Example:** text `CAT` at v7. Ana inserts `S` at 3, Ben inserts `MY ` at 0. The server takes Ben first (v8), so Ana's 3 becomes 6 (v9). Result: `MY CATS`. Without the shift: `MY SCAT`.

## Deep dive 2: history and loading

- Write a snapshot every ~100 operations or few minutes.
- **Open:** latest snapshot + operations after it.
- **Old version:** nearest earlier snapshot + replay up to that version.
- **Restore** creates a new version. It never deletes later ones.
- Merge very old operations into coarser versions to save space.

## Deep dive 3: offline and cursors

- **Offline:** queue edits with their base version. On reconnect the server shifts them past everything missed. The text always converges, though two people rewriting the same sentence may read oddly.
- **Cursors:** send at most ~20 a second, never save them, and shift them with the same rules as edits.

## What if it breaks?

| Failure | What happens |
|---|---|
| Owner server | Another takes ownership, rebuilds from snapshot + log. Clients resend unacknowledged edits |
| Two servers think they own it | A lease with a rising number. The log refuses writes with an old number |
| Repeat after a timeout | Client ID + sequence number, repeats ignored |
| Too many editors | Cap editors, others become viewers fed by a read-only stream |

## Depth by level

- **Mid:** WebSocket, operations, log, permissions.
- **Senior:** OT with a worked example, snapshots, ownership, reconnect.
- **Staff:** OT vs CRDT with reasons, split ownership, multi-region editing, history cost.

## Test yourself

> [!question]- Why not lock the paragraph someone is editing?
> It blocks others, and locks linger when a laptop goes to sleep. Merging small edits feels better.

> [!question]- Why does each document need a single owner?
> OT depends on one agreed order. Two servers would hand out the same version number to different edits.

> [!question]- What does a base version tell the server?
> What the author could see. Everything after it must be used to shift the edit.

> [!question]- The owner crashes after appending but before broadcasting. Is the edit lost?
> No. It is in the log. The new owner replays it, and clients fetch what they missed by version.

> [!question]- When would you choose CRDT?
> When devices must sync without a central server, or stay offline for long periods.
