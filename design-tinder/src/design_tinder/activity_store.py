"""Activity store adapter over SQLite for swipes, matches, and messages (chapter section 5.2)."""

import time
import uuid
from datetime import UTC, datetime

import aiosqlite

from design_tinder.database import Database
from design_tinder.models import ChatMessage, MatchRecord, MessageStatus, SwipeAction

MATCH_SELECT_SQL = "SELECT match_id, user_id_1, user_id_2, status, created_at FROM matches"


def parse_match_row(row: aiosqlite.Row) -> MatchRecord:
    return MatchRecord(
        match_id=str(row["match_id"]),
        user_id_1=str(row["user_id_1"]),
        user_id_2=str(row["user_id_2"]),
        status=str(row["status"]),
        created_at=datetime.fromisoformat(str(row["created_at"])),
    )


class ActivityStore:
    def __init__(self, database: Database) -> None:
        self.database = database

    async def record_swipe(self, swiper_id: str, swiped_id: str, action: SwipeAction) -> str:
        conn = self.database.active_connection()
        await conn.execute(
            "INSERT OR REPLACE INTO swipes (swiper_id, swiped_id, action, created_at) VALUES (?, ?, ?, ?)",
            (swiper_id, swiped_id, str(action), datetime.now(UTC).isoformat()),
        )
        await conn.commit()
        return f"sw_{uuid.uuid4().hex[:8]}"

    async def has_reverse_like(self, user_id: str, target_user_id: str) -> bool:
        cursor = await self.database.active_connection().execute(
            "SELECT 1 FROM swipes WHERE swiper_id = ? AND swiped_id = ? AND action = 'like'",
            (target_user_id, user_id),
        )
        return (await cursor.fetchone()) is not None

    async def create_match(self, user_a: str, user_b: str) -> MatchRecord:
        user_1 = min(user_a, user_b)
        user_2 = max(user_a, user_b)
        conn = self.database.active_connection()
        await conn.execute(
            "INSERT OR IGNORE INTO matches (match_id, user_id_1, user_id_2, status, created_at) VALUES (?, ?, ?, ?, ?)",
            (f"m_{uuid.uuid4().hex[:8]}", user_1, user_2, "active", datetime.now(UTC).isoformat()),
        )
        await conn.commit()
        cursor = await conn.execute(f"{MATCH_SELECT_SQL} WHERE user_id_1 = ? AND user_id_2 = ?", (user_1, user_2))
        row = await cursor.fetchone()
        if row is None:
            raise RuntimeError("Failed to read back created match")
        return parse_match_row(row)

    async def get_active_match(self, match_id: str) -> MatchRecord | None:
        cursor = await self.database.active_connection().execute(
            f"{MATCH_SELECT_SQL} WHERE match_id = ? AND status = 'active'", (match_id,)
        )
        row = await cursor.fetchone()
        return parse_match_row(row) if row is not None else None

    async def insert_message(self, match_id: str, sender_id: str, content: str) -> ChatMessage:
        now = datetime.now(UTC)
        message_id = f"{time.time_ns():020d}_{uuid.uuid4().hex[:6]}"
        conn = self.database.active_connection()
        await conn.execute(
            "INSERT INTO messages (match_id, message_id, sender_id, content, created_at) VALUES (?, ?, ?, ?, ?)",
            (match_id, message_id, sender_id, content, now.isoformat()),
        )
        await conn.commit()
        return ChatMessage(
            message_id=message_id, match_id=match_id, sender_id=sender_id, content=content, created_at=now
        )

    async def list_messages(self, match_id: str, limit: int = 50) -> list[ChatMessage]:
        cursor = await self.database.active_connection().execute(
            "SELECT message_id, match_id, sender_id, content, created_at FROM messages WHERE match_id = ? ORDER BY message_id ASC LIMIT ?",
            (match_id, limit),
        )
        messages: list[ChatMessage] = []
        for row in await cursor.fetchall():
            messages.append(
                ChatMessage(
                    message_id=str(row["message_id"]),
                    match_id=str(row["match_id"]),
                    sender_id=str(row["sender_id"]),
                    content=str(row["content"]),
                    created_at=datetime.fromisoformat(str(row["created_at"])),
                    status=MessageStatus.DELIVERED,
                )
            )
        return messages
