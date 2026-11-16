---
title: Object Storage
tags: [hld, case-study, infrastructure, storage, erasure-coding, durability]
difficulty: hard
last_revised:
---

# Object Storage

![[diagram-object-storage.excalidraw]]

> [!summary] 30-second answer
> Two systems: a database for records (name → where the pieces are) and a large fleet of disk servers for bytes. Data is cut into 10 pieces plus 4 calculated ones on 14 disks in different racks and zones. Any 10 are enough to read it. Bytes are stored first and the record last, so half a file is never visible. Checking and repairing run all the time.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Put, get, delete, buckets, rights, large files, versions, list | Partial changes, real folders, search | 11 nines, 99.99% up, <100 ms to the first byte |

**Two different promises.** Durable: the data still exists. Available: I can get it right now.

## Numbers

| What | Working | Result |
|---|---|---|
| Files | 100B × 1 MB | 100 PB |
| Records | 100B × 500 B | 50 TB, too much for one database |
| Space, 3 copies | 3 × 100 | 300 PB |
| Space, 10 + 4 | 1.4 × 100 | 140 PB |

Erasure coding saves 160 PB here. **At this size, that is the business.**

## API and data

- `PUT`, `GET` (with `Range`), `DELETE`, `LIST ?prefix=photos/&after=…`
- Multi-part: start → parts in any order → finish
- Object record: `bucket + name + version → size, checksum, rights, pieces`
- Block: ID → 14 places, checksum for each piece

"Folders" are only names with a slash in them.

## The two paths

**Write:** rights → choose places → cut and calculate → store pieces → write the record → "ok".

**Read:** rights → record → read 10 pieces (ask for 11 or 12, use the fastest) → check → stream.

## Decisions to defend

| | 3 copies | 10 + 4 pieces |
|---|---|---|
| Space | 3× | 1.4× |
| May lose | 2 | 4 |
| Read | One disk | 10 disks |
| Repair | Copy one | Read 10 pieces to make 1 |
| Use for | Small, hot | Large, normal |

## Deep dive 1: where do 11 nines come from?

Data is lost only if 5 of the 14 pieces are lost **before the first is repaired.**

- ~3% of disks die in a year. In a fleet of 10,000 that is almost one per day.
- **Repair time is the key number.** Pieces of one disk's blocks are spread over hundreds of others, so all help, and it takes hours instead of days.
- Failures come together: same rack, same power, same batch of disks. So spread on purpose.
- Bits can flip silently. A checker reads everything every few weeks and compares checksums.
- Most real losses come from bugs and people. So: versions, delayed deletion, careful roll-outs.

## Deep dive 2: small and large files

- **Small:** billions of tiny files would drown the disks in overhead. Append them to big blocks, and remember `block, position, length`.
- **Deleting** leaves holes. When a block is half empty, copy the living part to a new block.
- **Large:** parts of 5–100 MB, uploaded in parallel, repeated one by one if needed.

## Deep dive 3: records

- Split by range of `bucket/name`, so listing is a walk through neighbours.
- **Weakness:** names starting with the date all go to the last range. Split busy ranges automatically, and advise a random start.
- After "ok", everyone must see the new version. So record writes need a majority and reads the newest state.
- Overwriting creates a new version and moves a pointer.

## What if it breaks?

| Failure | What happens |
|---|---|
| Disk or server | Read from other pieces, rebuild |
| Whole zone | 14 pieces over 3 zones is 5 + 5 + 4: losing 5 at once is too many for 10 + 4. **Keep a wider code or copies per zone if you promise to survive this** |
| Upload stops | Invisible, cleaned later |
| Wrong checksum | Treat the piece as lost |

## Depth by level

- **Mid:** records and bytes apart, copies, parts.
- **Senior:** erasure coding, commit order, repair, small files.
- **Staff:** maths of losing data, zones, tiers and cost, moving data without a break.

## Test yourself

> [!question]- Why isn't RAID enough?
> It protects one machine. Machines, racks and buildings fail too.

> [!question]- Why ask for 12 pieces when 10 are enough?
> The slowest disk decides the time. With two extra you can ignore the two slowest.

> [!question]- Does 10 + 4 survive losing a zone out of three?
> No. One zone holds 5 pieces and only 4 may be lost. With 6 + 3 over three zones (3 each) it works, at 1.5× space.

> [!question]- Why can't you change bytes 100–200 of a file?
> All extra pieces would need recalculating, and readers could see a mix. Write a new version instead.

> [!question]- Where would you put rarely used data?
> In a wider code such as 17 + 3 on slow disks, or on tape. Cheap, but reading takes minutes or hours.
