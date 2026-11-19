"""SQLite adapter substituting PostgreSQL (users, preferences, matches) and Cassandra (swipes, messages)."""

import json
from datetime import UTC, datetime
from pathlib import Path

import aiosqlite

from design_tinder.models import AgeRange, Preferences, ProfileRecord, ProfileUpsert

SCHEMA_SQL = (
    "CREATE TABLE IF NOT EXISTS users (user_id TEXT PRIMARY KEY, name TEXT NOT NULL, bio TEXT NOT NULL, birth_date TEXT NOT NULL, gender TEXT NOT NULL, photos TEXT NOT NULL, last_active TEXT NOT NULL);"
    "CREATE INDEX IF NOT EXISTS idx_users_last_active ON users (last_active);"
    "CREATE TABLE IF NOT EXISTS preferences (user_id TEXT PRIMARY KEY REFERENCES users (user_id), min_age INTEGER NOT NULL, max_age INTEGER NOT NULL, gender_preference TEXT NOT NULL, max_distance_km INTEGER NOT NULL);"
    "CREATE TABLE IF NOT EXISTS swipes (swiper_id TEXT NOT NULL, swiped_id TEXT NOT NULL, action TEXT NOT NULL, created_at TEXT NOT NULL, PRIMARY KEY (swiper_id, swiped_id));"
    "CREATE TABLE IF NOT EXISTS matches (match_id TEXT PRIMARY KEY, user_id_1 TEXT NOT NULL, user_id_2 TEXT NOT NULL, status TEXT NOT NULL, created_at TEXT NOT NULL, UNIQUE (user_id_1, user_id_2));"
    "CREATE INDEX IF NOT EXISTS idx_matches_user_1 ON matches (user_id_1, status);"
    "CREATE INDEX IF NOT EXISTS idx_matches_user_2 ON matches (user_id_2, status);"
    "CREATE TABLE IF NOT EXISTS messages (match_id TEXT NOT NULL, message_id TEXT NOT NULL, sender_id TEXT NOT NULL, content TEXT NOT NULL, created_at TEXT NOT NULL, PRIMARY KEY (match_id, message_id));"
)
PROFILE_SELECT_SQL = "SELECT u.*, p.min_age, p.max_age, p.gender_preference, p.max_distance_km FROM users u JOIN preferences p ON p.user_id = u.user_id"


def parse_profile_row(row: aiosqlite.Row) -> ProfileRecord:
    raw = dict(row)
    raw["photos"] = json.loads(str(raw["photos"]))
    raw["preferences"] = Preferences(
        age_range=AgeRange(min=int(raw["min_age"]), max=int(raw["max_age"])),
        gender_preference=json.loads(str(raw["gender_preference"])),
        max_distance_km=int(raw["max_distance_km"]),
    )
    return ProfileRecord.model_validate(raw)


class Database:
    def __init__(self, db_path: Path) -> None:
        self.db_path = db_path
        self.connection: aiosqlite.Connection | None = None

    async def connect(self) -> None:
        conn = await aiosqlite.connect(self.db_path)
        conn.row_factory = aiosqlite.Row
        await conn.executescript(f"PRAGMA journal_mode=WAL; PRAGMA busy_timeout=5000; {SCHEMA_SQL}")
        await conn.commit()
        self.connection = conn

    async def close(self) -> None:
        if self.connection is not None:
            await self.connection.close()
            self.connection = None

    def active_connection(self) -> aiosqlite.Connection:
        if self.connection is None:
            raise RuntimeError("Database is not connected")
        return self.connection

    async def upsert_profile_and_preferences(self, user_id: str, profile: ProfileUpsert) -> ProfileRecord:
        now = datetime.now(UTC)
        conn = self.active_connection()
        prefs = profile.preferences
        user_row = (
            user_id,
            profile.name,
            profile.bio,
            profile.birth_date.isoformat(),
            profile.gender,
            json.dumps(profile.photos),
            now.isoformat(),
        )
        pref_row = (
            user_id,
            prefs.age_range.min,
            prefs.age_range.max,
            json.dumps(prefs.gender_preference),
            prefs.max_distance_km,
        )
        await conn.execute("INSERT OR REPLACE INTO users VALUES (?, ?, ?, ?, ?, ?, ?)", user_row)
        await conn.execute("INSERT OR REPLACE INTO preferences VALUES (?, ?, ?, ?, ?)", pref_row)
        await conn.commit()
        return ProfileRecord(**profile.model_dump(exclude={"latitude", "longitude"}), user_id=user_id, last_active=now)

    async def get_profile(self, user_id: str) -> ProfileRecord | None:
        cursor = await self.active_connection().execute(f"{PROFILE_SELECT_SQL} WHERE u.user_id = ?", (user_id,))
        row = await cursor.fetchone()
        return parse_profile_row(row) if row is not None else None

    async def get_profiles_by_ids(self, user_ids: list[str]) -> dict[str, ProfileRecord]:
        if not user_ids:
            return {}
        placeholders = ",".join("?" for _ in user_ids)
        cursor = await self.active_connection().execute(
            f"{PROFILE_SELECT_SQL} WHERE u.user_id IN ({placeholders})", tuple(user_ids)
        )
        return {str(row["user_id"]): parse_profile_row(row) for row in await cursor.fetchall()}
