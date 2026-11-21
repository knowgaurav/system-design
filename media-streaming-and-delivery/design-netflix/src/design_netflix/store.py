import aiosqlite

from design_netflix.models import (
    ContentMetadata,
    ContentStatus,
    StorageObject,
    SubscriptionTier,
    UserAccount,
    UserProfile,
    ViewingHistoryEntry,
)

SCHEMA = """
CREATE TABLE IF NOT EXISTS users(user_id TEXT PRIMARY KEY, subscription_tier TEXT NOT NULL, region TEXT NOT NULL);
CREATE TABLE IF NOT EXISTS profiles(
    profile_id TEXT PRIMARY KEY, user_id TEXT NOT NULL, name TEXT NOT NULL, is_kids_profile INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS content(content_id TEXT PRIMARY KEY, metadata TEXT NOT NULL);
CREATE TABLE IF NOT EXISTS viewing_history(
    profile_id TEXT NOT NULL, content_id TEXT NOT NULL, watched_at INTEGER NOT NULL,
    progress_seconds INTEGER NOT NULL, completed INTEGER NOT NULL, PRIMARY KEY (profile_id, content_id)
);
CREATE INDEX IF NOT EXISTS idx_viewing_history_recent ON viewing_history(profile_id, watched_at DESC, content_id);
CREATE TABLE IF NOT EXISTS origin_objects(object_key TEXT PRIMARY KEY, payload TEXT NOT NULL);
"""


async def upsert_content(database: aiosqlite.Connection, content: ContentMetadata) -> None:
    await database.execute(
        "INSERT OR REPLACE INTO content VALUES (?, ?)", (content.content_id, content.model_dump_json())
    )
    await database.commit()


async def read_content(database: aiosqlite.Connection, content_id: str) -> ContentMetadata | None:
    async with database.execute("SELECT metadata FROM content WHERE content_id = ?", (content_id,)) as cursor:
        row = await cursor.fetchone()
    return None if row is None else ContentMetadata.model_validate_json(row[0])


async def list_ready_content(database: aiosqlite.Connection) -> list[ContentMetadata]:
    async with database.execute("SELECT metadata FROM content") as cursor:
        rows = await cursor.fetchall()
    ready_items: list[ContentMetadata] = []
    for row in rows:
        item = ContentMetadata.model_validate_json(row[0])
        if item.status == ContentStatus.READY:
            ready_items.append(item)
    return ready_items


async def mark_content_ready(
    database: aiosqlite.Connection, content_id: str, manifest_url: str, duration_seconds: int
) -> None:
    existing = await read_content(database, content_id)
    if existing is None:
        return
    ready = existing.model_copy(
        update={"status": ContentStatus.READY, "manifest_url": manifest_url, "duration_seconds": duration_seconds}
    )
    await upsert_content(database, ready)


async def read_user(database: aiosqlite.Connection, user_id: str) -> UserAccount | None:
    sql = "SELECT user_id, subscription_tier, region FROM users WHERE user_id = ?"
    async with database.execute(sql, (user_id,)) as cursor:
        row = await cursor.fetchone()
    if row is None:
        return None
    return UserAccount(user_id=row[0], subscription_tier=SubscriptionTier(row[1]), region=row[2])


async def read_profile(database: aiosqlite.Connection, profile_id: str) -> UserProfile | None:
    sql = "SELECT profile_id, user_id, name, is_kids_profile FROM profiles WHERE profile_id = ?"
    async with database.execute(sql, (profile_id,)) as cursor:
        row = await cursor.fetchone()
    if row is None:
        return None
    return UserProfile(profile_id=row[0], user_id=row[1], name=row[2], is_kids_profile=bool(row[3]))


async def list_viewing_history(database: aiosqlite.Connection, profile_id: str) -> list[ViewingHistoryEntry]:
    sql = """SELECT profile_id, content_id, watched_at, progress_seconds, completed
             FROM viewing_history WHERE profile_id = ? ORDER BY watched_at DESC, content_id"""
    async with database.execute(sql, (profile_id,)) as cursor:
        rows = await cursor.fetchall()
    entries: list[ViewingHistoryEntry] = []
    for row in rows:
        entries.append(
            ViewingHistoryEntry(
                profile_id=row[0],
                content_id=row[1],
                watched_at=int(row[2]),
                progress_seconds=int(row[3]),
                completed=bool(row[4]),
            )
        )
    return entries


async def put_origin_object(database: aiosqlite.Connection, item: StorageObject) -> None:
    await database.execute("INSERT OR REPLACE INTO origin_objects VALUES (?, ?)", (item.object_key, item.payload))
    await database.commit()


async def get_origin_object(database: aiosqlite.Connection, object_key: str) -> StorageObject | None:
    async with database.execute("SELECT payload FROM origin_objects WHERE object_key = ?", (object_key,)) as cursor:
        row = await cursor.fetchone()
    return None if row is None else StorageObject(object_key=object_key, payload=row[0])
