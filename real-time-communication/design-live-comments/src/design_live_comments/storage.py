"""Indexed SQLite history: Database Design and Stream Playback."""

import time
from typing import cast
from uuid import uuid4

import aiosqlite

from design_live_comments.models import Comment, CommentRequest, Cursor, HistoryPage
from design_live_comments.tracing import TraceContext, TraceEnvelope


class CommentStore:
    def __init__(self, connection: aiosqlite.Connection) -> None:
        self.connection = connection

    async def initialize(self) -> None:
        await self.connection.executescript("""
            PRAGMA journal_mode=DELETE;
            PRAGMA synchronous=FULL;
            CREATE TABLE IF NOT EXISTS streams (
                stream_id TEXT PRIMARY KEY, started_at_ns INTEGER NOT NULL
            );
            CREATE TABLE IF NOT EXISTS comments (
                stream_id TEXT NOT NULL, created_at_ns INTEGER NOT NULL,
                comment_id TEXT NOT NULL, offset_ms INTEGER NOT NULL,
                trace_id TEXT NOT NULL, envelope TEXT NOT NULL,
                PRIMARY KEY(stream_id, created_at_ns, comment_id)
            );
            CREATE INDEX IF NOT EXISTS playback
                ON comments(stream_id, offset_ms, created_at_ns, comment_id);
        """)
        await self.connection.commit()

    async def append(
        self, stream_id: str, request: CommentRequest, trace: TraceContext
    ) -> TraceEnvelope[Comment]:
        now = time.time_ns()
        await self.connection.execute(
            "INSERT OR IGNORE INTO streams VALUES (?,?)", (stream_id, now)
        )
        async with self.connection.execute(
            "SELECT started_at_ns FROM streams WHERE stream_id=?", (stream_id,)
        ) as query:
            stream = await query.fetchone()
        async with self.connection.execute(
            "SELECT MAX(created_at_ns) FROM comments WHERE stream_id=?", (stream_id,)
        ) as query:
            latest = await query.fetchone()
        assert stream is not None and latest is not None
        created_at = max(now, int(latest[0] or 0) + 1)
        comment = Comment(
            comment_id=uuid4().hex,
            stream_id=stream_id,
            created_at_ns=created_at,
            offset_ms=(created_at - int(stream[0])) // 1_000_000,
            user_id=request.user_id,
            username=request.username,
            text=request.text,
        )
        envelope = TraceEnvelope[Comment].wrap(comment, trace)
        await self.connection.execute(
            "INSERT INTO comments VALUES (?,?,?,?,?,?)",
            (
                stream_id,
                created_at,
                comment.comment_id,
                comment.offset_ms,
                trace.trace_id,
                envelope.model_dump_json(),
            ),
        )
        await self.connection.commit()
        return envelope

    async def page(
        self,
        stream_id: str,
        after: Cursor,
        through: Cursor | None,
        start_ms: int | None,
        end_ms: int | None,
        limit: int,
    ) -> HistoryPage:
        async with self.connection.execute(
            "SELECT created_at_ns,comment_id FROM comments WHERE stream_id=? "
            "ORDER BY created_at_ns DESC,comment_id DESC LIMIT 1",
            (stream_id,),
        ) as query:
            latest = await query.fetchone()
        high_water = Cursor(
            stream_id=stream_id,
            created_at_ns=int(latest[0]) if latest else 0,
            comment_id=str(latest[1]) if latest else "",
        )
        upper = through or high_water
        if (after.created_at_ns, after.comment_id) > (
            high_water.created_at_ns,
            high_water.comment_id,
        ):
            raise ValueError("cursor is ahead of this stream")
        async with self.connection.execute(
            """SELECT envelope FROM comments WHERE stream_id=?
               AND (created_at_ns,comment_id)>(?,?) AND (created_at_ns,comment_id)<=(?,?)
               AND offset_ms>=? AND offset_ms<? ORDER BY created_at_ns,comment_id LIMIT ?""",
            (
                stream_id,
                after.created_at_ns,
                after.comment_id,
                upper.created_at_ns,
                upper.comment_id,
                start_ms or 0,
                end_ms if end_ms is not None else 2**63 - 1,
                limit + 1,
            ),
        ) as query:
            rows = cast(list[tuple[str]], await query.fetchall())
        comments = [TraceEnvelope[Comment].model_validate_json(str(row[0])) for row in rows[:limit]]
        next_cursor = None
        if len(rows) > limit:
            next_cursor = (
                Cursor.for_comment(comments[-1].payload)
                .model_copy(update={"start_ms": start_ms, "end_ms": end_ms})
                .encode()
            )
        return HistoryPage(
            comments=comments,
            high_water=upper.encode(),
            next_pagination_token=next_cursor,
            next_start_time=end_ms / 1000 if end_ms is not None and next_cursor is None else None,
        )
