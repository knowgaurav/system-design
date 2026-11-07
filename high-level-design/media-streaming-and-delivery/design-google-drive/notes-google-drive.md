---
title: Google Drive
tags: [hld, case-study, storage, sync, chunking, deduplication]
difficulty: medium
last_revised:
---

# Google Drive

![[diagram-google-drive.excalidraw]]

> [!summary] 30-second answer
> The client cuts a file into 4 MB blocks and names each by its hash. The server says which blocks it lacks, the client uploads only those, then commits a new version, which is just an ordered list of blocks. Other devices get a small alert, ask "what changed since my cursor?", and download only the missing blocks. If two devices changed the same file, keep both.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Upload, download, sync, share, versions | Live co-editing, content search, scanning | Never lose a file, resume uploads, sync in seconds |

## Numbers

| What | Working | Result |
|---|---|---|
| Storage | 500M × 5 GB | 2.5 EB |
| Requests | 500M a day ÷ 86,400 × 3 | ~17K/s at peak |
| Upload traffic | 100M × 500 KB ÷ 86,400 | ~580 MB/s |
| Largest file | 10 GB ÷ 4 MB | 2,500 blocks |

Records about files are thousands of times smaller than the files. **Two systems: a careful database and a cheap block store.**

## API and data

| Call | Notes |
|---|---|
| `POST /files` | Send hashes, get back which blocks are missing |
| `PUT` to signed links | Blocks go straight to storage |
| `POST /files/{id}/commit` | New version. `409` if the base version is old |
| `GET /changes?cursor=…` | Everything since last time |

- `files`: id, owner, parent folder, name, current version
- `versions`: file + number → ordered block list
- `blocks`: hash (key), size, use count
- `shares`: file or folder, person, role

## The two paths

**Save:** cut + hash → ask what is missing → upload those → commit in one transaction → event.

**Catch up:** alert → changes after cursor → compare blocks → download missing → rebuild → move cursor.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| 4 MB blocks | Whole file | Resume, small updates, no repeats. Smaller means more records, larger means more resending |
| Commit last | Record first | Others never see half a file |
| SQL for records | NoSQL | Moving a folder and changing rights must be all-or-nothing |
| Alert + cursor | Push the full change | Alerts can be lost or repeated without harm |

## Deep dive 1: blocks

- **Fixed-size weakness:** insert one byte at the start and every block shifts, so all hashes change.
- **Content-defined blocks** choose cut points from the data itself, so only the area around the edit changes. More CPU, far less upload. Worth it for text-like files.
- **Shared blocks:** the same file from many people is stored once.
- **Security:** never let "I know the hash" mean "I may read it". Check rights on the file. To avoid leaking whether a file exists, share blocks only within one user or company.

## Deep dive 2: conflicts

1. Each commit says which version it was based on.
2. If the current version is newer, the server answers `409`.
3. The client saves its copy as a second file next to the first, and tells the user.
4. Rename, move and delete need rules too. A safe one: an edit beats a delete.

## Deep dive 3: sharing and deleting

- Rights are inherited from folders. Checking means walking up the tree, so cache the result and clear it on change.
- Links with a secret are stored as a share with an expiry.
- Deleting moves to a bin. After 30 days, versions go. A block goes only when nothing uses it, plus a waiting period, since an upload may be about to use it.

## What if it breaks?

| Failure | What happens |
|---|---|
| Network drops mid-upload | Ask again which blocks are missing, continue |
| Lost alert | Regular check with the cursor |
| Commit sent twice | Same request ID, same answer |
| Database primary | A synchronous copy takes over, no committed file is lost |
| Damaged block | The hash shows it. Read another copy |

## Depth by level

- **Mid:** blocks, records separate from content, sync by alert.
- **Senior:** cursor, conflicts, commit order, clean-up.
- **Staff:** content-defined blocks, sharing across users vs privacy, folder rights at scale, storage cost.

## Test yourself

> [!question]- Why upload blocks before the commit?
> If the client dies in between, we have a few unused blocks. The other way round, we have a broken file.

> [!question]- Why a cursor instead of "changes since 10:42"?
> Clocks differ, and two changes can share a time. A counter per user misses nothing.

> [!question]- Someone edits one line in a 1 GB file. How much is sent?
> One 4 MB block with fixed sizes, if the length didn't change. If it did, everything after it, unless blocks are content-defined.

> [!question]- What goes wrong if the cleaner is too eager?
> It deletes a block that a running upload was told we already have. So wait before deleting.

> [!question]- Why not simply let the last save win?
> The other person's work disappears without a trace. Two files are a nuisance, lost work is a disaster.
