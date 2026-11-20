"""
Topic 2: Message storage, idempotent writes, receipts, offline catch-up and cursor pagination.

Real infra (Cassandra / ScyllaDB, write-heavy, time-ordered, no joins):

    CREATE TABLE messages (
        conversation_id text,
        bucket          text,            -- 'YYYY-MM': keeps hot conversations from growing unbounded partitions
        message_id      bigint,          -- Snowflake ID (or timeuuid)
        sender_id       text,
        content         text,
        PRIMARY KEY ((conversation_id, bucket), message_id)
    ) WITH CLUSTERING ORDER BY (message_id DESC);

    CREATE TABLE user_inbox (            -- one row per recipient, written with the message (fan-out on write)
        user_id         text,
        message_id      bigint,
        conversation_id text,
        PRIMARY KEY (user_id, message_id)
    ) WITH default_time_to_live = 2592000;

    CREATE TABLE message_receipts (      -- per-recipient status, needed for groups ("read by 12 of 50")
        message_id bigint,
        user_id    text,
        status     tinyint,
        PRIMARY KEY (message_id, user_id)
    );

    Dedup     : Redis SET dedup:{sender_id}:{client_message_id} {message_id} NX EX 86400 as the fast path;
                Cassandra INSERT ... IF NOT EXISTS (LWT) only if you need a hard guarantee.
    Atomicity : message row + inbox rows go in one LOGGED BATCH, so a crash cannot store a message
                that no recipient will ever be told about.
    Markers   : delivery_markers(user_id, device_id) -> last acked message_id (Cassandra or Redis HASH).
"""

from __future__ import annotations

import base64
import binascii
import bisect
import json
from collections import defaultdict
from collections.abc import Iterable
from dataclasses import dataclass
from datetime import UTC, datetime
from operator import attrgetter

from models import Message, MessageStatus, SendRequest, SnowflakeIdGenerator

MAX_PAGE_SIZE = 100
_message_id_key = attrgetter("message_id")


@dataclass(frozen=True, slots=True)
class PersistResult:
    message: Message
    is_duplicate: bool


@dataclass(frozen=True, slots=True)
class HistoryPage:
    messages: list[Message]
    next_cursor: str | None
    has_more: bool


def month_bucket(timestamp_ms: int) -> str:
    return datetime.fromtimestamp(timestamp_ms / 1000, tz=UTC).strftime("%Y-%m")


def encode_cursor(before_message_id: int) -> str:
    return base64.urlsafe_b64encode(json.dumps({"before": before_message_id}).encode()).decode()


def decode_cursor(cursor: str) -> int:
    try:
        payload = json.loads(base64.urlsafe_b64decode(cursor.encode()))
    except (binascii.Error, json.JSONDecodeError, UnicodeDecodeError) as error:
        raise ValueError("malformed cursor") from error
    before_message_id = payload.get("before") if isinstance(payload, dict) else None
    if not isinstance(before_message_id, int):
        raise ValueError("malformed cursor")
    return before_message_id


class MessageStore:
    def __init__(self, id_generator: SnowflakeIdGenerator) -> None:
        self._id_generator = id_generator
        self._partitions: dict[tuple[str, str], list[Message]] = defaultdict(list)
        self._buckets_by_conversation: dict[str, set[str]] = defaultdict(set)
        self._messages_by_id: dict[int, Message] = {}
        self._dedup_index: dict[tuple[str, str], int] = {}
        self._inboxes: dict[str, list[int]] = defaultdict(list)
        self._receipts: dict[int, dict[str, MessageStatus]] = {}
        self._delivery_markers: dict[str, int] = {}

    def persist(self, request: SendRequest, conversation_id: str, recipient_ids: Iterable[str]) -> PersistResult:
        """Persist BEFORE any delivery attempt: once this returns, the message can never be lost (single tick)."""
        dedup_key = (request.sender_id, request.client_message_id)
        if (existing_id := self._dedup_index.get(dedup_key)) is not None:
            return PersistResult(self._messages_by_id[existing_id], is_duplicate=True)

        message_id = self._id_generator.next_id()
        message = Message(
            message_id=message_id,
            conversation_id=conversation_id,
            sender_id=request.sender_id,
            content=request.content,
            client_message_id=request.client_message_id,
            created_at_ms=SnowflakeIdGenerator.timestamp_ms_of(message_id),
        )
        bucket = month_bucket(message.created_at_ms)
        bisect.insort(self._partitions[(conversation_id, bucket)], message, key=_message_id_key)
        self._buckets_by_conversation[conversation_id].add(bucket)
        self._messages_by_id[message_id] = message
        self._dedup_index[dedup_key] = message_id

        recipient_receipts: dict[str, MessageStatus] = {}
        for recipient_id in recipient_ids:
            bisect.insort(self._inboxes[recipient_id], message_id)
            recipient_receipts[recipient_id] = MessageStatus.SENT
        self._receipts[message_id] = recipient_receipts
        return PersistResult(message, is_duplicate=False)

    def get(self, message_id: int) -> Message | None:
        return self._messages_by_id.get(message_id)

    def fetch_undelivered(self, user_id: str) -> list[Message]:
        """Offline delivery and multi-device sync share ONE path: everything after the user's marker."""
        inbox = self._inboxes.get(user_id, [])
        start_index = bisect.bisect_right(inbox, self._delivery_markers.get(user_id, 0))
        return [self._messages_by_id[message_id] for message_id in inbox[start_index:]]

    def advance_marker(self, user_id: str, message_id: int) -> None:
        self._delivery_markers[user_id] = max(self._delivery_markers.get(user_id, 0), message_id)

    def apply_receipt(self, message_id: int, user_id: str, status: MessageStatus) -> MessageStatus | None:
        """
        Moves one recipient's status forward and returns the NEW aggregate status (what the sender's
        checkmarks show) only when it changed. Stale/out-of-order receipts are ignored.
        Real infra: for big groups keep delivered/read COUNTERS (Redis HINCRBY) instead of min() over rows.
        """
        recipient_receipts = self._receipts.get(message_id)
        if recipient_receipts is None or user_id not in recipient_receipts:
            return None
        if status <= recipient_receipts[user_id]:
            return None
        aggregate_before = min(recipient_receipts.values())
        recipient_receipts[user_id] = status
        aggregate_after = min(recipient_receipts.values())
        return aggregate_after if aggregate_after != aggregate_before else None

    def fetch_page(self, conversation_id: str, cursor: str | None = None, limit: int = 50) -> HistoryPage:
        """
        Newest-first, cursor-based pagination (never OFFSET: skipping 1M rows is O(n)).
        Real infra: SELECT ... WHERE conversation_id=? AND bucket=? AND message_id < ? LIMIT ?,
        walking back one month bucket at a time until the page is full.
        """
        page_size = max(1, min(limit, MAX_PAGE_SIZE))
        before_message_id = decode_cursor(cursor) if cursor else None
        collected: list[Message] = []

        for bucket in sorted(self._buckets_by_conversation.get(conversation_id, ()), reverse=True):
            partition = self._partitions[(conversation_id, bucket)]
            end_index = (
                bisect.bisect_left(partition, before_message_id, key=_message_id_key)
                if before_message_id is not None
                else len(partition)
            )
            needed_count = page_size + 1 - len(collected)
            collected.extend(reversed(partition[max(0, end_index - needed_count):end_index]))
            if len(collected) > page_size:
                break

        has_more = len(collected) > page_size
        page_messages = collected[:page_size]
        next_cursor = encode_cursor(page_messages[-1].message_id) if has_more else None
        return HistoryPage(page_messages, next_cursor, has_more)
