import aiosqlite

from design_youtube.models import ContentObject, VideoMetadata

SCHEMA = """
CREATE TABLE IF NOT EXISTS videos(video_id INTEGER PRIMARY KEY, metadata TEXT);
CREATE TABLE IF NOT EXISTS parts(video_id INTEGER, part_number INTEGER, content TEXT,
    PRIMARY KEY(video_id, part_number));
CREATE TABLE IF NOT EXISTS objects(object_key TEXT PRIMARY KEY, content TEXT);
"""


async def write_part(database: aiosqlite.Connection, video_id: int, number: int, part: ContentObject) -> None:
    await database.execute("INSERT OR REPLACE INTO parts VALUES (?, ?, ?)", (video_id, number, part.content))
    await database.commit()


async def assemble_parts(database: aiosqlite.Connection, video_id: int) -> ContentObject:
    async with database.execute(
        "SELECT content FROM parts WHERE video_id=? ORDER BY part_number", (video_id,)
    ) as cursor:
        parts = await cursor.fetchall()
    return ContentObject(content="".join(part[0] for part in parts))


async def write_video(database: aiosqlite.Connection, video: VideoMetadata) -> None:
    await database.execute("INSERT OR REPLACE INTO videos VALUES (?, ?)", (video.video_id, video.model_dump_json()))
    await database.commit()


async def read_video(database: aiosqlite.Connection, video_id: int) -> VideoMetadata:
    async with database.execute("SELECT metadata FROM videos WHERE video_id=?", (video_id,)) as cursor:
        row = await cursor.fetchone()
    assert row is not None
    return VideoMetadata.model_validate_json(row[0])


async def write_object(database: aiosqlite.Connection, key: str, content: ContentObject) -> None:
    await database.execute("INSERT OR REPLACE INTO objects VALUES (?, ?)", (key, content.content))
    await database.commit()


async def read_object(database: aiosqlite.Connection, key: str) -> ContentObject:
    async with database.execute("SELECT content FROM objects WHERE object_key=?", (key,)) as cursor:
        row = await cursor.fetchone()
    assert row is not None
    return ContentObject(content=row[0])
