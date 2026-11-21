"""Immutable content-addressed object access, substituting for cloud storage."""

from typing import cast

import aiosqlite


async def contains_block(database: aiosqlite.Connection, block_hash: str) -> bool:
    async with database.execute(
        "SELECT 1 FROM objects WHERE block_hash=?", (block_hash,)
    ) as query:
        return await query.fetchone() is not None


async def insert_block(
    database: aiosqlite.Connection, block_hash: str, content: bytes
) -> None:
    await database.execute(
        "INSERT OR IGNORE INTO objects VALUES (?, ?)", (block_hash, content)
    )
    await database.commit()


async def read_block(database: aiosqlite.Connection, block_hash: str) -> bytes | None:
    async with database.execute(
        "SELECT content FROM objects WHERE block_hash=?", (block_hash,)
    ) as query:
        record = await query.fetchone()
    if record is None:
        return None
    return cast(bytes, record[0])
