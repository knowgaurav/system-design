import aiosqlite

from design_netflix.models import ContentMetadata, ContentStatus, StorageObject

SCHEMA = """
CREATE TABLE IF NOT EXISTS content(content_id TEXT PRIMARY KEY, metadata TEXT NOT NULL);
CREATE TABLE IF NOT EXISTS origin_objects(object_key TEXT PRIMARY KEY, payload TEXT NOT NULL);
"""


async def upsert_content(database: aiosqlite.Connection, content: ContentMetadata) -> None:
    await database.execute(
        "INSERT OR REPLACE INTO content VALUES (?, ?)",
        (content.content_id, content.model_dump_json()),
    )
    await database.commit()


async def read_content(database: aiosqlite.Connection, content_id: str) -> ContentMetadata | None:
    async with database.execute("SELECT metadata FROM content WHERE content_id = ?", (content_id,)) as cursor:
        row = await cursor.fetchone()
    return None if row is None else ContentMetadata.model_validate_json(row[0])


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


async def put_origin_object(database: aiosqlite.Connection, item: StorageObject) -> None:
    await database.execute("INSERT OR REPLACE INTO origin_objects VALUES (?, ?)", (item.object_key, item.payload))
    await database.commit()


async def get_origin_object(database: aiosqlite.Connection, object_key: str) -> StorageObject | None:
    async with database.execute("SELECT payload FROM origin_objects WHERE object_key = ?", (object_key,)) as cursor:
        row = await cursor.fetchone()
    return None if row is None else StorageObject(object_key=object_key, payload=row[0])
