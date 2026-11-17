---
title: Message Queue
tags: [hld, case-study, infrastructure, log, partitioning, replication]
difficulty: hard
last_revised:
---

# Message Queue

![[diagram-messaging-queue.excalidraw]]

> [!summary] 30-second answer
> A topic is split into partitions, and each is a file you only add to. The key decides the partition, so messages with the same key stay in order. One leader takes writes, followers copy, and "ok" comes after a majority has it. Readers fetch and remember a number, their place. Nothing is deleted by reading, so many groups use the same data at their own speed.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Send, read, order per key, read again, reader groups | Delays, priorities, changing messages | 1M/s, <100 ms, 7 days, confirmed = safe |

## Numbers

| What | Working | Result |
|---|---|---|
| In | 1M × 1 KB | 1 GB/s |
| Kept | 1 GB/s × 7 days | ~605 TB, ×3 = ~1.8 PB |
| Partitions | 1 GB/s ÷ 10 MB/s | 100 at least. Take 200–300 to grow |
| Network | 1 in + 2 copies + readers | Several GB/s. Often the real limit |

## API and data

- `send(topic, key, value) → partition, number`
- `fetch(topic, partition, from, max)`: waits briefly if there is nothing new
- `commit(group, partition, number)`
- On disk: files of ~1 GB + a small index `number → position`

## Why is it so fast?

1. **Only adding at the end.** Disks love that.
2. **The memory of the operating system** holds the newest data, and most readers want exactly that.
3. **Bundles:** hundreds of messages are sent, stored and fetched together, compressed.
4. **Zero copy:** bytes go from file to network without passing through the program.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Readers fetch | Push to them | Each at its own speed, bundles are easy |
| Place per group | A mark per message | One number instead of millions |
| Delete by age | Delete after reading | New groups can start from the past |
| Majority | All copies | One slow server must not stop writing |

## Deep dive 1: never lose a message

- `acks=0`: don't wait. `acks=1`: leader has it, lost if it dies now. **`acks=all` + at least 2 copies up to date:** safe.
- Followers that are too far behind don't count as "up to date".
- Only an up-to-date follower may become leader. Taking another one brings the system back sooner but loses data.
- Readers only see messages that enough copies have. Otherwise they could read something that later vanishes.

## Deep dive 2: once, at least once, at most once

| Order | After a crash |
|---|---|
| Save place → work | Message is skipped: at most once |
| Work → save place | Message is repeated: **at least once** |
| Work + place in one transaction | Exactly once in effect |

- Sender repeats: number per sender, and the leader ignores what it already has.
- Outside systems: use a unique key, so doing it twice changes nothing.

## Deep dive 3: groups and moving

- One partition goes to one reader of a group. More readers than partitions: some have nothing to do.
- When a reader comes or goes, partitions are shared out again. Move as few as possible, so work doesn't stop for all.
- **Adding partitions later changes where keys go.** Order around that moment is broken. So plan enough from the start.

## Different kinds of queue

| | Log (Kafka) | Task queue (RabbitMQ, SQS) |
|---|---|---|
| After reading | Stays | Gone |
| Order | Per partition | Hardly |
| One slow message | Blocks its partition | Others go on |
| Good for | Events, many readers | Jobs, one worker each |

## What if it breaks?

| Failure | What happens |
|---|---|
| Leader | Up-to-date follower takes over in seconds |
| Controller | Several exist, majority chooses a new one |
| Bad message | A few tries, then a separate topic, with an alarm |
| Readers behind | More readers, up to the number of partitions |

## Depth by level

- **Mid:** topics, partitions, groups, place.
- **Senior:** copies, confirmations, repeats, sharing out again.
- **Staff:** cheap storage for old files, many customers, regions, moving partitions.

## Test yourself

> [!question]- 10 partitions, 12 readers in a group. What happens?
> Ten work, two wait as spares.

> [!question]- How do you get full order over all messages?
> One partition, and so one reader at a time. Nearly always, order per key is what is really needed.

> [!question]- A reader takes 10 minutes for one message. What goes wrong?
> It is thought dead and its partition moves. The message is then worked on twice. Use a task queue for such jobs.

> [!question]- Why does the leader not wait for the disk?
> Being in the memory of several machines is safer than on one disk, and much faster.

> [!question]- One customer sends 40% of all messages. Problem?
> With the customer as key, one partition gets it all. Use customer + order as key, if order per order is enough.
