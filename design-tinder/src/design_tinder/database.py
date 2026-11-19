"""SQLite adapter substituting PostgreSQL (users, preferences, matches) and Cassandra (swipes, messages)."""

import json
from datetime import UTC, date, datetime
from pathlib import Path

import aiosqlite

from design_tinder.models import AgeRange, Preferences, ProfileRecord, ProfileUpsert

SCHEMA_SQL = """
CREATE TABLE IF NOT EXISTS users (user_id TEXT PRIMARY KEY, name TEXT NOT NULL, bio TEXT NOT NULL, birth_date TEXT NOT NULL, gender TEXT NOT NULL, photos TEXT NOT NULL, last_active TEXT NOT NULL);
CREATE INDEX IF NOT EXISTS idx_users_last_active ON users (last_active);
CREATE TABLE IF NOT EXISTS preferences (user_id TEXT PRIMARY KEY REFERENCES users (user_id), min_age INTEGER NOT NULL, max_age INTEGER NOT NULL, gender_preference TEXT NOT NULL, max_distance_km INTEGER NOT NULL);
CREATE TABLE IF NOT EXISTS swipes (swiper_id TEXT NOT NULL, swiped_id TEXT NOT NULL, action TEXT NOT NULL, created_at TEXT NOT NULL, PRIMARY KEY (swiper_id, swiped_id));
CREATE TABLE IF NOT EXISTS matches (match_id TEXT PRIMARY KEY, user_id_1 TEXT NOT NULL, user_id_2 TEXT NOT NULL, status TEXT NOT NULL, created_at TEXT NOT NULL, UNIQUE (user_id_1, user_id_2));
CREATE INDEX IF NOT EXISTS idx_matches_user_1 ON matches (user_id_1, status);
CREATE INDEX IF NOT EXISTS idx_matches_user_2 ON matches (user_id_2, status);
CREATE TABLE IF NOT EXISTS messages (match_id TEXT NOT NULL, message_id TEXT NOT NULL, sender_id TEXT NOT NULL, content TEXT NOT NULL, created_at TEXT NOT NULL, PRIMARY KEY (match_id, message_id));
"""

PROFILE_SELECT_SQL = (
    "SELECT u.user_id, u.name, u.bio, u.birth_date, u.gender, u.photos, u.last_active, "
    "p.min_age, p.max_age, p.gender_preference, p.max_distance_km "
    "FROM users u JOIN preferences p ON p.user_id = u.user_id"
)
UPSERT_USER_SQL = (
    "INSERT OR REPLACE INTO users (user_id, name, bio, birth_date, gender, photos, last_active) "
    "VALUES (?, ?, ?, ?, ?, ?, ?)"
)
UPSERT_PREFS_SQL = (
    "INSERT OR REPLACE INTO preferences (user_id, min_age, max_age, gender_preference, max_distance_km) "
    "VALUES (?, ?, ?, ?, ?)"
)


def parse_profile_row(row: aiosqlite.Row) -> ProfileRecord:
    """Convert a joined users + preferences row into a ProfileRecord."""
    return ProfileRecord(
        user_id=str(row["user_id"]),
        name=str(row["name"]),
        bio=str(row["bio"]),
        photos=json.loads(str(row["photos"])),
        birth_date=date.fromisoformat(str(row["birth_date"])),
        gender=str(row["gender"]),
        last_active=datetime.fromisoformat(str(row["last_active"])),
        preferences=Preferences(
            age_range=AgeRange(min=int(row["min_age"]), max=int(row["max_age"])),
            gender_preference=json.loads(str(row["gender_preference"])),
            max_distance_km=int(row["max_distance_km"]),
        ),
    )


class Database:
    def __init__(self, db_path: Path) -> None:
        self.db_path = db_path
        self.connection: aiosqlite.Connection | None = None

    async def connect(self) -> None:
        """Open SQLite in WAL mode and ensure Section 5.2 tables exist."""
        connection = await aiosqlite.connect(self.db_path)
        connection.row_factory = aiosqlite.Row
        await connection.execute("PRAGMA journal_mode=WAL")
        await connection.execute("PRAGMA busy_timeout=5000")
        await connection.executescript(SCHEMA_SQL)
        await connection.commit()
        self.connection = connection

    async def close(self) -> None:
        if self.connection is not None:
            await self.connection.close()
            self.connection = None

    def active_connection(self) -> aiosqlite.Connection:
        if self.connection is None:
            raise RuntimeError("Database is not connected")
        return self.connection

    async def upsert_profile_and_preferences(self, user_id: str, profile_input: ProfileUpsert) -> ProfileRecord:
        """Insert or update rows in users and preferences."""
        now = datetime.now(UTC)
        connection = self.active_connection()
        prefs = profile_input.preferences
        user_params = (
            user_id,
            profile_input.name,
            profile_input.bio,
            profile_input.birth_date.isoformat(),
            profile_input.gender,
            json.dumps(profile_input.photos),
            now.isoformat(),
        )
        pref_params = (
            user_id,
            prefs.age_range.min,
            prefs.age_range.max,
            json.dumps(prefs.gender_preference),
            prefs.max_distance_km,
        )
        await connection.execute(UPSERT_USER_SQL, user_params)
        await connection.execute(UPSERT_PREFS_SQL, pref_params)
        await connection.commit()
        return ProfileRecord(
            **profile_input.model_dump(exclude={"latitude", "longitude"}), user_id=user_id, last_active=now
        )

    async def get_profile(self, user_id: str) -> ProfileRecord | None:
        """Fetch one user's profile joined with preferences."""
        cursor = await self.active_connection().execute(f"{PROFILE_SELECT_SQL} WHERE u.user_id = ?", (user_id,))
        row = await cursor.fetchone()
        return parse_profile_row(row) if row is not None else None

    async def get_profiles_by_ids(self, user_ids: list[str]) -> dict[str, ProfileRecord]:
        """Batch-fetch user profiles and preferences for a list of user IDs."""
        if not user_ids:
            return {}
        placeholders = ",".join("?" for _ in user_ids)
        cursor = await self.active_connection().execute(
            f"{PROFILE_SELECT_SQL} WHERE u.user_id IN ({placeholders})", tuple(user_ids)
        )
        rows = await cursor.fetchall()
        return {str(row["user_id"]): parse_profile_row(row) for row in rows}
