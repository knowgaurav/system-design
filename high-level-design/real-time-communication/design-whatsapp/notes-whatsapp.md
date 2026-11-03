---
title: WhatsApp
tags: [hld, case-study, real-time, websocket, messaging, fan-out]
difficulty: medium
last_revised:
---

# WhatsApp

![[diagram-whatsapp.excalidraw]]

> [!summary] 30-second answer
> Each phone keeps a WebSocket open to one chat server. A message is saved to Cassandra first, then acknowledged, then forwarded to the server that holds the receiver. If the receiver is offline, a push alert wakes the phone, and on reconnect it fetches everything after its last marker. Retries plus a client-made ID give "never lost, never shown twice".

## Scope

| In | Out | Quality targets |
|---|---|---|
| 1:1 and group chat (500 max), ticks, presence, history on all devices, push alerts | Media, calls, encryption details | <100 ms online, 99.99% up, no lost messages, ordered within a chat |

## Numbers

| What | Working | Result |
|---|---|---|
| Messages | 500M users × 40 | 20B/day, ~230K/s, peak (3×) ~700K/s |
| Open connections | 10% of 500M | 50M, plan for 100M at peak |
| Chat servers | 50M ÷ 50K each | 1,000, about 2,000 at peak |
| Text storage | 20B × 100 B | 2 TB/day, ~730 TB/year before copies |

Capacity is not the hard part. **Holding connections and finding the right server is.**

## API and data

- **WebSocket:** `send`, `receive`, `status`, `typing`
- **HTTP:** `GET /chats/{id}/messages?before=…`, `GET /users/{id}/presence`

| Store | Holds | Key |
|---|---|---|
| Cassandra `messages` | Text, sender, time | Partition: chat + month. Sorted by time-based ID |
| Cassandra `chat_list` | Last message and unread count per user | Partition: user |
| Cassandra `receipts` | Status per member | Partition: message |
| PostgreSQL | Users, groups, members | Needs joins and transactions |
| Redis | user → chat server, presence | Expires by itself |

For 1:1 chats, build the chat ID from the two user IDs in sorted order, so both sides get the same one.

## The two paths

**Receiver online:** send → chat server saves → ack (✓) → look up receiver's server → forward → push → phone acks (✓✓).

**Receiver offline:** send → save → ack (✓) → delivery task in Kafka → push alert → phone reconnects → fetch after marker → ✓✓.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| WebSocket | Long polling, SSE | Both sides send constantly. Keep long polling as a fallback for strict networks |
| Save before delivery | Deliver first | An acknowledged message must survive a crash |
| Cassandra for messages | PostgreSQL | Heavy writes and one simple query: latest N in a chat |
| Server time for order | Phone time | Phone clocks are unreliable |
| Kafka topics split by receiver | One topic per user | Kafka can't manage that many topics |

## Deep dive 1: delivery guarantees

- **At-least-once + dedupe = looks like exactly once.** The phone creates `client_id`, retries until acknowledged, and the server ignores repeats.
- **Ack only after the write succeeds.** This is what the first tick promises.
- **Status only moves forward:** sent → delivered → read. A late "delivered" never overwrites "read".
- **Order:** one connection keeps order, but retries and several devices do not. Sort by server ID, and let the phone re-sort if a gap fills late.

## Deep dive 2: groups

- **Small group (<100):** the sender's server does it. Look up all members in one batch, group them by chat server, and send one copy per server.
- **Large group:** publish once to Kafka and let workers split the members.
- **Store the message once.** Only receipts and chat-list rows are per member. Update chat lists lazily for big groups.

## Deep dive 3: presence and many devices

- **Presence:** heartbeat every few seconds refreshes a Redis key. No heartbeat for ~30 s means offline. Wait before announcing it, so a tunnel doesn't cause flicker.
- **Limit who is told:** send presence only to people with that chat open, not to every contact.
- **Devices:** each device has its own marker. Sync is "give me everything after my marker".

## What if it breaks?

| Failure | What happens |
|---|---|
| Chat server | Its phones reconnect elsewhere and catch up from the marker. Add random delay so they don't all arrive at once |
| Session store | Saving still works. Servers re-register connected users |
| Kafka | Live chat works. Offline alerts are late, messages are safe in Cassandra |
| Very active chat | Month in the partition key keeps partitions bounded |

## Depth by level

- **Mid:** WebSocket, session lookup, save, offline delivery.
- **Senior:** dedupe, ordering, group fan-out, partition growth.
- **Staff:** many regions, reconnect storms, encryption's effect on search and groups, cost per connection.

## Test yourself

> [!question]- The server saved the message but its ack was lost. What does the user see?
> The phone retries with the same `client_id`. The server finds it, stores nothing, and acks again. One message, one tick.

> [!question]- How does chat server 1 find the receiver?
> It asks Redis for user → server. No entry means offline.

> [!question]- Why does a single `status` column fail for groups?
> Each member receives and reads at a different time, so you need one receipt row per member.

> [!question]- Why isn't the balancer enough to route a message?
> It places new connections. After that, only the session store knows which server holds a given user.

> [!question]- What would end-to-end encryption change?
> The server stores text it can't read, so no server-side search, and groups need a shared key that changes when members leave.
