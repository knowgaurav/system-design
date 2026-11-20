"""
Topic 1: Session registry + presence.

Chat servers are STATEFUL (each holds specific users' WebSockets), so we need a fast
lookup: "which chat server is user X connected to right now?"

Real infra (Redis Cluster, sharded by user_id):
    connect     -> SET session:{user_id} {server_id} EX 60
    heartbeat   -> EXPIRE session:{user_id} 60            (client pings every ~25s)
    lookup      -> GET session:{user_id}
    batch       -> MGET / pipeline for group fan-out (one round trip for N members)
    disconnect  -> Lua compare-and-delete: DEL only if value == my server_id,
                   so a slow disconnect never wipes a newer session on another server
    last seen   -> SET last_seen:{user_id} {epoch_ms}     (no TTL), written on disconnect;
                   expired sessions caught by keyspace notifications or a sweeper
    presence UI -> push presence changes only to users who currently have that chat open
                   (subscribe on open), never to every contact: avoids a presence fan-out storm.

Here: a dict with lazy TTL expiry and an injectable clock so the demo can fast-forward time.
"""

from __future__ import annotations

import time
from collections.abc import Callable, Iterable
from dataclasses import dataclass


@dataclass(slots=True)
class _SessionEntry:
    server_id: str
    expires_at: float


@dataclass(frozen=True, slots=True)
class Presence:
    user_id: str
    is_online: bool
    last_seen_at: float | None


class SessionRegistry:
    def __init__(self, ttl_seconds: float = 60.0, clock: Callable[[], float] = time.time) -> None:
        if ttl_seconds <= 0:
            raise ValueError("ttl_seconds must be positive")
        self._ttl_seconds = ttl_seconds
        self._clock = clock
        self._sessions: dict[str, _SessionEntry] = {}
        self._last_seen: dict[str, float] = {}

    def register(self, user_id: str, server_id: str) -> None:
        self._sessions[user_id] = _SessionEntry(server_id, self._clock() + self._ttl_seconds)

    def heartbeat(self, user_id: str, server_id: str) -> bool:
        entry = self._live_entry(user_id)
        if entry is None or entry.server_id != server_id:
            return False
        entry.expires_at = self._clock() + self._ttl_seconds
        return True

    def unregister(self, user_id: str, server_id: str) -> None:
        entry = self._sessions.get(user_id)
        if entry is None or entry.server_id != server_id:
            return
        del self._sessions[user_id]
        self._last_seen[user_id] = self._clock()

    def locate(self, user_id: str) -> str | None:
        entry = self._live_entry(user_id)
        return entry.server_id if entry else None

    def locate_many(self, user_ids: Iterable[str]) -> dict[str, str | None]:
        return {user_id: self.locate(user_id) for user_id in user_ids}

    def presence(self, user_id: str) -> Presence:
        if self._live_entry(user_id) is not None:
            return Presence(user_id, is_online=True, last_seen_at=None)
        return Presence(user_id, is_online=False, last_seen_at=self._last_seen.get(user_id))

    def _live_entry(self, user_id: str) -> _SessionEntry | None:
        entry = self._sessions.get(user_id)
        if entry is None:
            return None
        if entry.expires_at <= self._clock():
            del self._sessions[user_id]
            self._last_seen[user_id] = entry.expires_at
            return None
        return entry
