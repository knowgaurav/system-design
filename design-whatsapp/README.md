# Design WhatsApp: High-Level Implementation (Revision Kit)

Pure Python simulation of the 4 parts interviewers probe most. Each module's docstring maps the
in-memory piece to the real infrastructure you would name in the interview.

```bash
cd whatsapp && python3 demo.py        # Python 3.12+, no dependencies
python3 -m mypy --strict .            # optional type check
```

| # | File | Topic | Real infra it stands in for |
|---|------|-------|-----------------------------|
| 1 | `session_registry.py` | Which chat server holds each user's socket, heartbeat TTL, presence | Redis `SET EX` / `EXPIRE` / `MGET`, Lua compare-and-delete |
| 2 | `message_store.py` | Persist-first, dedup via `client_message_id`, inbox + marker catch-up, receipts, cursor pagination | Cassandra / ScyllaDB tables, Redis `SET NX` dedup |
| 3 | `chat_server.py` | WebSocket routing, server-to-server forwarding, ✓ / ✓✓ / blue ticks, offline push | WebSocket servers, gRPC or Redis Pub/Sub backplane, Kafka, APNs/FCM |
| 4 | `group_fanout.py` | Hybrid fan-out: direct for small groups, queued workers for large ones | PostgreSQL membership + Redis cache, Kafka consumer group |
| - | `models.py` | Snowflake IDs, `conversation_id` derivation | Per-node Snowflake / Cassandra `timeuuid` |
| - | `demo.py` | 6 end-to-end scenarios | - |

## 60-second recap (say this out loud)

1. **Push, not pull.** Persistent WebSocket per online user, about 50k per node, so about 1-2k chat servers. Long polling is the fallback.
2. **Chat servers are stateful**, so a **session registry** (Redis, TTL plus heartbeat) answers "where is Bob?"
3. **Persist before delivery.** ✓ means stored. Dedup on `(sender_id, client_message_id)` makes retries safe.
4. **Ordering** comes from server-assigned, time-sortable IDs (Snowflake). Never trust client clocks.
5. **Delivery is at-least-once, plus client dedup by `message_id`, which makes it effectively-once.** Unacked messages stay after the user's **marker** and are replayed on reconnect. Offline delivery and multi-device sync use this same path.
6. **Receipts are per recipient** (`message_receipts`). The sender's tick is the minimum across recipients. Status only moves forward.
7. **Groups use hybrid fan-out.** Below the threshold, the sender's server delivers directly. At or above it, chunks go to Kafka workers. Recipients are always **batched by chat server**.
8. **Storage:** Cassandra is partitioned by `(conversation_id, month_bucket)` and clustered by `message_id DESC`. Pagination is cursor-based, never `OFFSET`. Users and groups go in PostgreSQL.

## Trade-offs worth volunteering

- **Write amplification:** an inbox row per recipient, so a 500-member group means 500 writes. Hence the group cap, TTL on inbox rows, and lazy unread counts.
- **Backplane:** a direct gRPC mesh is simple but hard at thousands of nodes. Pub/Sub decouples senders from server addresses.
- **Presence storms:** push presence only to users who have that chat open, never to every contact.
- **Hot partitions:** the month bucket bounds partition size for long-lived, busy chats.
- **Exactly-once is a client illusion.** The real guarantee is at-least-once plus idempotency.
