"""Real SQLite persistence; no external database needed.

The indexed (stream_id, comment_id) log stands in for Cassandra's partition +
clustering keys. The outbox removes the unsafe DB-write / broker-publish dual write.
Only this module knows SQL; the rest of the example deals with Comment objects.
"""

import sqlite3
import threading
import time
from typing import List, Optional, Tuple

from models import Comment


class CommentStore:
    def __init__(self, path: str = ":memory:") -> None:
        self.db = sqlite3.connect(path, check_same_thread=False)
        self.db.row_factory = sqlite3.Row
        self.lock = threading.RLock()
        self.db.executescript("""
            PRAGMA journal_mode = WAL;
            PRAGMA synchronous = FULL;
            PRAGMA foreign_keys = ON;
            CREATE TABLE IF NOT EXISTS streams (
                stream_id TEXT PRIMARY KEY,
                started_at_ms INTEGER NOT NULL
            );
            CREATE TABLE IF NOT EXISTS comments (
                comment_id INTEGER PRIMARY KEY AUTOINCREMENT,
                stream_id TEXT NOT NULL REFERENCES streams(stream_id),
                user_id TEXT NOT NULL,
                username TEXT NOT NULL,
                comment_text TEXT NOT NULL,
                created_at_ms INTEGER NOT NULL,
                offset_ms INTEGER NOT NULL,
                client_message_id TEXT NOT NULL,
                UNIQUE(stream_id, user_id, client_message_id)
            );
            CREATE INDEX IF NOT EXISTS comments_by_stream
                ON comments(stream_id, comment_id);
            CREATE INDEX IF NOT EXISTS comments_by_playback
                ON comments(stream_id, offset_ms, comment_id);
            CREATE TABLE IF NOT EXISTS outbox (
                comment_id INTEGER PRIMARY KEY REFERENCES comments(comment_id),
                published INTEGER NOT NULL DEFAULT 0
            );
        """)

    def create_stream(self, stream_id: str, started_at_ms: Optional[int] = None) -> None:
        with self.lock, self.db:
            self.db.execute(
                "INSERT OR IGNORE INTO streams VALUES (?, ?)",
                (stream_id, started_at_ms if started_at_ms is not None else time.time_ns() // 1_000_000),
            )

    def stream_start(self, stream_id: str) -> int:
        with self.lock:
            row = self.db.execute(
                "SELECT started_at_ms FROM streams WHERE stream_id = ?", (stream_id,)
            ).fetchone()
        if row is None:
            raise KeyError("stream not found: " + stream_id)
        return row[0]

    def append(self, stream_id: str, user_id: str, username: str,
               text: str, client_message_id: str) -> Tuple[Comment, bool]:
        with self.lock, self.db:
            started_at = self.stream_start(stream_id)
            previous = self.db.execute(
                "SELECT * FROM comments WHERE stream_id=? AND user_id=? AND client_message_id=?",
                (stream_id, user_id, client_message_id),
            ).fetchone()
            if previous is not None:
                if previous["comment_text"] != text:
                    raise ValueError("client_message_id already used for different text")
                return Comment(**dict(previous)), False
            # Server time is authoritative. Clamp a backwards clock step to retain ordering.
            last = self.db.execute(
                "SELECT MAX(created_at_ms) FROM comments WHERE stream_id=?", (stream_id,)
            ).fetchone()[0]
            now = max(time.time_ns() // 1_000_000, started_at, last or started_at)
            cursor = self.db.execute(
                """INSERT INTO comments
                   (stream_id,user_id,username,comment_text,created_at_ms,offset_ms,client_message_id)
                   VALUES (?,?,?,?,?,?,?)""",
                (stream_id, user_id, username, text, now, now - started_at, client_message_id),
            )
            comment_id = cursor.lastrowid
            self.db.execute("INSERT INTO outbox(comment_id) VALUES (?)", (comment_id,))
            return Comment(comment_id, stream_id, user_id, username, text,
                           now, now - started_at, client_message_id), True

    def latest_id(self, stream_id: str) -> int:
        self.stream_start(stream_id)
        with self.lock:
            return self.db.execute(
                "SELECT COALESCE(MAX(comment_id),0) FROM comments WHERE stream_id=?",
                (stream_id,),
            ).fetchone()[0]

    def read(self, stream_id: str, after: int = 0, through: Optional[int] = None,
             start_ms: int = 0, end_ms: int = 2**63 - 1, limit: int = 100) -> List[Comment]:
        with self.lock:
            rows = self.db.execute(
                """SELECT * FROM comments WHERE stream_id=? AND comment_id>? AND comment_id<=?
                   AND offset_ms>=? AND offset_ms<? ORDER BY comment_id LIMIT ?""",
                (stream_id, after, through if through is not None else 2**63 - 1,
                 start_ms, end_ms, limit),
            ).fetchall()
        return [Comment(**dict(row)) for row in rows]

    def pending(self, limit: int = 100) -> List[Comment]:
        with self.lock:
            rows = self.db.execute(
                """SELECT c.* FROM outbox o JOIN comments c USING(comment_id)
                   WHERE o.published=0 ORDER BY o.comment_id LIMIT ?""", (limit,)
            ).fetchall()
        return [Comment(**dict(row)) for row in rows]

    def mark_published(self, comment_id: int) -> None:
        with self.lock, self.db:
            self.db.execute("UPDATE outbox SET published=1 WHERE comment_id=?", (comment_id,))

    def inspect(self) -> dict:
        with self.lock:
            return {
                table: [dict(row) for row in self.db.execute("SELECT * FROM " + table)]
                for table in ("streams", "comments", "outbox")
            }

    def close(self) -> None:
        self.db.close()
