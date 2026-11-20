"""
Shared domain models, time-ordered ID generation and conversation ID derivation.

Real infra notes:
    - IDs: every Message Service node runs its own Snowflake generator with a unique
      machine_id (assigned by ZooKeeper/etcd, or a Kubernetes StatefulSet ordinal).
      No network round trip per ID, and IDs sort by time, so they double as the
      Cassandra clustering key. Cassandra-native alternative: a TIMEUUID column via now().
    - Server time is the source of truth for ordering; client timestamps are display-only.
"""

from __future__ import annotations

import hashlib
import threading
import time
from dataclasses import dataclass
from enum import IntEnum, StrEnum


class RecipientType(StrEnum):
    USER = "user"
    GROUP = "group"


class MessageStatus(IntEnum):
    """Ordered on purpose: status may only move forward (SENT -> DELIVERED -> READ)."""

    SENT = 1
    DELIVERED = 2
    READ = 3


@dataclass(frozen=True, slots=True)
class SendRequest:
    sender_id: str
    recipient_id: str
    recipient_type: RecipientType
    content: str
    client_message_id: str


@dataclass(frozen=True, slots=True)
class Message:
    message_id: int
    conversation_id: str
    sender_id: str
    content: str
    client_message_id: str
    created_at_ms: int


def current_time_ms() -> int:
    return time.time_ns() // 1_000_000


class SnowflakeIdGenerator:
    """
    64-bit, roughly time-sortable IDs:  41 bits ms-since-epoch | 10 bits machine | 12 bits sequence.
    Gives 4096 IDs per ms per node and ~69 years of range from CUSTOM_EPOCH_MS.
    """

    CUSTOM_EPOCH_MS = 1_704_067_200_000
    MACHINE_ID_BITS = 10
    SEQUENCE_BITS = 12
    MAX_MACHINE_ID = (1 << MACHINE_ID_BITS) - 1
    MAX_SEQUENCE = (1 << SEQUENCE_BITS) - 1

    def __init__(self, machine_id: int) -> None:
        if not 0 <= machine_id <= self.MAX_MACHINE_ID:
            raise ValueError(f"machine_id must be within 0..{self.MAX_MACHINE_ID}")
        self._machine_id = machine_id
        self._last_timestamp_ms = -1
        self._sequence = 0
        self._lock = threading.Lock()

    def next_id(self) -> int:
        with self._lock:
            # Clock moved backwards (NTP adjustment): stay on the last ms to keep IDs monotonic.
            timestamp_ms = max(current_time_ms(), self._last_timestamp_ms)
            if timestamp_ms == self._last_timestamp_ms:
                self._sequence = (self._sequence + 1) & self.MAX_SEQUENCE
                if self._sequence == 0:
                    timestamp_ms = self._wait_for_next_ms(self._last_timestamp_ms)
            else:
                self._sequence = 0
            self._last_timestamp_ms = timestamp_ms
            return (
                ((timestamp_ms - self.CUSTOM_EPOCH_MS) << (self.MACHINE_ID_BITS + self.SEQUENCE_BITS))
                | (self._machine_id << self.SEQUENCE_BITS)
                | self._sequence
            )

    @classmethod
    def timestamp_ms_of(cls, snowflake_id: int) -> int:
        return (snowflake_id >> (cls.MACHINE_ID_BITS + cls.SEQUENCE_BITS)) + cls.CUSTOM_EPOCH_MS

    @staticmethod
    def _wait_for_next_ms(last_timestamp_ms: int) -> int:
        timestamp_ms = current_time_ms()
        while timestamp_ms <= last_timestamp_ms:
            timestamp_ms = current_time_ms()
        return timestamp_ms


def derive_conversation_id(sender_id: str, recipient_id: str, recipient_type: RecipientType) -> str:
    """
    1:1 -> hash(sorted pair) so A->B and B->A land in the SAME Cassandra partition.
    Group -> the group_id already identifies the conversation.
    The client never sends conversation_id; the server derives it on both write and read.
    """
    if recipient_type is RecipientType.GROUP:
        return f"group:{recipient_id}"
    low_user_id, high_user_id = sorted((sender_id, recipient_id))
    digest = hashlib.sha256(f"{low_user_id}|{high_user_id}".encode()).hexdigest()[:16]
    return f"dm:{digest}"
