"""Immutable content-addressed object access, substituting for cloud storage."""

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
