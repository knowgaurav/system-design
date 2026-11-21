"""Read-only assertions against the real stores; these are not extra product APIs."""

import hashlib
from typing import cast

import aiosqlite
import asyncpg

from design_google_drive.models import BlockReference, CommitResult
from design_google_drive.settings import settings
from design_google_drive.tracing import TraceContext, TraceEvent, trace_event
from design_google_drive.wiring import DatabasePool


async def verify_unpublished(file_name: str, trace: TraceContext) -> None:
    async with asyncpg.create_pool(settings.database_url, min_size=1) as database:
        count = await database.fetchval(
            "SELECT count(*) FROM files WHERE name=$1", file_name
        )
    assert count == 0, "An incomplete file became visible"
    trace_event(TraceEvent.READ, trace, "incomplete file visible=0")


async def read_committed_manifest(
    database: DatabasePool, result: CommitResult, trace: TraceContext
) -> list[BlockReference]:
    records = await database.fetch(
        "SELECT block_order,block_hash,size FROM version_blocks JOIN blocks USING(block_hash) "
        "WHERE version_id=$1 ORDER BY block_order",
        result.version_id,
    )
    blocks = [BlockReference.model_validate(dict(record)) for record in records]
    trace_event(
        TraceEvent.READ,
        trace,
        f"committed manifest order={[block.block_order for block in blocks]}",
    )
    return blocks


async def verify_version_and_change(
    database: DatabasePool, result: CommitResult, content: bytes
) -> None:
    version = await database.fetchrow(
        "SELECT file_id,version_number,size,checksum FROM file_versions WHERE version_id=$1",
        result.version_id,
    )
    assert version is not None
    assert version["file_id"] == result.file_id
    assert version["version_number"] == 1
    assert version["size"] == len(content)
    assert version["checksum"] == hashlib.sha256(content).hexdigest()
    changes = await database.fetchval(
        "SELECT count(*) FROM change_log WHERE file_id=$1 AND version_id=$2 AND position=$3",
        result.file_id,
        result.version_id,
        int(result.cursor),
    )
    assert changes == 1, "Publication lost its matching change-log row"


async def verify_reference_counts(database: DatabasePool) -> None:
    mismatches = await database.fetchval(
        "SELECT count(*) FROM blocks WHERE reference_count <> "
        "(SELECT count(DISTINCT version_id) FROM version_blocks "
        "WHERE version_blocks.block_hash=blocks.block_hash)"
    )
    assert mismatches == 0, "Repeated chunk positions inflated reference counts"


async def verify_stored_bytes(blocks: list[BlockReference], content: bytes) -> None:
    reconstructed = bytearray()
    async with aiosqlite.connect(settings.object_database) as database:
        for block in blocks:
            async with database.execute(
                "SELECT content FROM objects WHERE block_hash=?", (block.block_hash,)
            ) as query:
                record = await query.fetchone()
            assert record is not None
            chunk = cast(bytes, record[0])
            assert hashlib.sha256(chunk).hexdigest() == block.block_hash
            assert len(chunk) == block.size
            reconstructed.extend(chunk)
    assert bytes(reconstructed) == content, (
        "Stored bytes did not reconstruct the source"
    )


async def verify_committed_upload(
    result: CommitResult, content: bytes, trace: TraceContext
) -> None:
    async with asyncpg.create_pool(settings.database_url, min_size=1) as database:
        blocks = await read_committed_manifest(database, result, trace)
        await verify_version_and_change(database, result, content)
        await verify_reference_counts(database)
    await verify_stored_bytes(blocks, content)
    trace_event(TraceEvent.READ, trace, "version + change_log + object bytes verified")
    print(
        f"PASS: {len(content)} bytes; {len(blocks)} ordered references; "
        f"{len({block.block_hash for block in blocks})} unique objects"
    )
    print(
        "PASS: incomplete file invisible; duplicate chunk harmless; reference counts correct"
    )
